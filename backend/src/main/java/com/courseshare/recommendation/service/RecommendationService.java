package com.courseshare.recommendation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseshare.common.api.PageResult;
import com.courseshare.common.util.PageQuery;
import com.courseshare.recommendation.client.QdrantClient;
import com.courseshare.recommendation.mapper.RecommendationMapper;
import com.courseshare.recommendation.vo.RecommendationCandidateVO;
import com.courseshare.recommendation.vo.RecommendationFeedVO;
import com.courseshare.recommendation.vo.RecommendedResourceVO;
import com.courseshare.recommendation.vo.ResourceInterestVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 个性化推荐服务
 * 两条推荐链路：语义向量推荐（主链路） + 兜底规则推荐（降级链路）
 * 向量推荐失败、用户无行为、Qdrant不可用时，自动切到兜底推荐，保证页面一定有内容
 */
@Service
public class RecommendationService {

    private final RecommendationMapper recommendationMapper;
    private final QdrantClient qdrantClient;
    // 配置项：Qdrant一次召回的topK数量，配置文件默认60
    private final int topK;

    /**
     * 构造注入
     * @param recommendationMapper 推荐相关Mapper，查询用户行为、资源基础信息
     * @param qdrantClient 向量库客户端，用于向量检索
     * @param topK 配置文件读取召回数量，做边界限制：最小12，最大200
     */
    public RecommendationService(
            RecommendationMapper recommendationMapper,
            QdrantClient qdrantClient,
            @Value("${qdrant.top-k:60}") int topK) {
        this.recommendationMapper = recommendationMapper;
        this.qdrantClient = qdrantClient;
        this.topK = Math.max(12, Math.min(200, topK));
    }

    /**
     * 推荐入口方法，控制器直接调用
     * @param userId 用户id，null代表游客
     * @param query 分页参数
     * @return 推荐结果VO，包含推荐列表、类型、提示文案
     */
    public RecommendationFeedVO feed(Long userId, PageQuery query) {
        // 用户已登录 && Qdrant配置正常，尝试走语义向量推荐
        if (userId != null && qdrantClient.configured()) {
            try {
                RecommendationFeedVO semantic = semantic(userId, query);
                // 语义推荐成功返回，直接给前端
                if (semantic != null) {
                    return semantic;
                }
            } catch (RuntimeException ignored) {
                // 向量链路异常（Qdrant超时、接口报错等），静默捕获，自动降级到兜底推荐
                // 注释：外部AI/Qdrant故障必须降级到确定性规则推荐
            }
        }
        // 游客、无行为、向量链路异常，全部走兜底推荐
        return fallback(userId, query);
    }

    /**
     * 语义向量个性化推荐核心逻辑
     * 原理：根据用户最近行为，加权融合向量得到用户兴趣向量，再去Qdrant检索相似资源
     */
    private RecommendationFeedVO semantic(Long userId, PageQuery query) {
        // 查询用户最近20条行为记录（浏览、收藏等）
        List<ResourceInterestVO> interests = recommendationMapper.selectRecentInterests(userId, 20);
        // 用户没有任何行为，无法生成兴趣向量，返回null，触发降级
        if (interests.isEmpty()) {
            return null;
        }
        // 根据行为里的资源id，批量从Qdrant取出这些资源的向量
        Map<Long, double[]> vectors = qdrantClient.vectors(
                interests.stream().map(ResourceInterestVO::getResourceId).toList()
        );
        // 拿到的向量为空，无法构建用户画像，降级
        if (vectors.isEmpty()) {
            return null;
        }

        // 初始化用户兴趣向量，维度和资源向量一致
        double[] profile = new double[vectors.values().iterator().next().length];
        double totalWeight = 0;
        LocalDateTime now = LocalDateTime.now();

        // 遍历每一条用户行为，计算权重，加权累加向量
        for (ResourceInterestVO interest : interests) {
            double[] vector = vectors.get(interest.getResourceId());
            // 向量不存在或者维度不匹配，跳过这条行为
            if (vector == null || vector.length != profile.length) {
                continue;
            }
            // 计算这条行为距今多少天
            double ageDays = interest.getLastActivityAt() == null
                    ? 30
                    : Math.max(0, Duration.between(interest.getLastActivityAt(), now).toHours() / 24.0);
            // 时间衰减系数：越新的行为权重越高，30天衰减到0；最低不低于0.1
            double recency = Math.max(0.1, 1.0 - ageDays / 30.0);
            // 总权重 = 行为本身权重 * 时间衰减系数
            double weight = Math.max(1, interest.getWeight() == null ? 1 : interest.getWeight()) * recency;
            totalWeight += weight;
            // 向量加权累加
            for (int index = 0; index < profile.length; index++) {
                profile[index] += vector[index] * weight;
            }
        }
        // 总权重为0，兴趣向量无效，降级
        if (totalWeight <= 0) {
            return null;
        }
        // 向量归一化：加权求和之后除以总权重，得到用户兴趣中心向量
        for (int index = 0; index < profile.length; index++) {
            profile[index] /= totalWeight;
        }

        // 计算召回数量：保证足够多候选，避免分页后内容太少，最多300
        int limit = Math.max(
                topK,
                (int) Math.min(300, query.normalizedPage() * query.normalizedSize() * 3)
        );
        // 使用用户兴趣向量在Qdrant中做相似度检索
        List<QdrantClient.QdrantCandidate> points = qdrantClient.search(profile, limit);
        if (points.isEmpty()) {
            return null;
        }
        // 保存资源id和Qdrant返回的原始相似度分数
        Map<Long, Double> semanticScores = new LinkedHashMap<>();
        points.forEach(point -> semanticScores.put(point.resourceId(), point.score()));

        // 根据召回id批量查MySQL，补齐资源详情、热度等业务字段
        List<RecommendationCandidateVO> candidates = recommendationMapper.selectCandidatesByIds(
                new ArrayList<>(semanticScores.keySet()),
                userId
        );
        if (candidates.isEmpty()) {
            return null;
        }

        // 获取这批候选里最大热度分，用来归一化热度分
        double maxQuality = candidates.stream()
                .mapToDouble(item -> value(item.getPopularScore()))
                .max()
                .orElse(1);

        // 对每一条候选资源做综合打分，按综合分降序
        List<RecommendedResourceVO> scored = candidates.stream()
                .map(candidate -> scoreSemantic(
                        candidate,
                        semanticScores.getOrDefault(candidate.getId(), 0.0),
                        maxQuality,
                        interests
                ))
                .sorted(Comparator.comparing(RecommendedResourceVO::getRecommendationScore).reversed())
                .toList();

        // 分页、做多样性打散
        PageResult<RecommendedResourceVO> page = toPage(scored, query, true);
        return new RecommendationFeedVO(
                page,
                "semantic",
                true,
                "根据最近 30 天的学习与收藏行为生成个性化推荐"
        );
    }

    /**
     * 语义链路综合打分函数
     * 权重：语义相似度0.7 + 热度质量0.2 + 新鲜度0.1
     */
    private RecommendedResourceVO scoreSemantic(
            RecommendationCandidateVO candidate,
            double rawSemantic,
            double maxQuality,
            List<ResourceInterestVO> interests) {
        // Qdrant余弦相似度范围[-1,1]，映射到[0,1]
        double semantic = clamp((rawSemantic + 1.0) / 2.0);
        // 热度归一化到0~1
        double quality = maxQuality <= 0
                ? 0
                : clamp(value(candidate.getPopularScore()) / maxQuality);
        // 新鲜度 0~1
        double freshness = freshness(candidate.getPublishedAt());
        // 加权综合得分
        double score = semantic * 0.7 + quality * 0.2 + freshness * 0.1;

        RecommendedResourceVO result = copy(candidate);
        result.setRecommendationScore(round(score));
        result.setSemantic(true);
        // 找和当前资源同分类的用户行为，生成推荐理由
        ResourceInterestVO basis = interests.stream()
                .filter(item -> item.getCategoryId().equals(candidate.getCategoryId()))
                .findFirst()
                .orElse(interests.get(0));
        result.setRecommendationReason("与最近学习的《" + basis.getTitle() + "》语义相关");
        return result;
    }

    /**
     * 兜底推荐链路（无向量、向量失败、游客）
     * 基于热度、新鲜度、用户关注分类做规则推荐，不依赖向量
     */
    private RecommendationFeedVO fallback(Long userId, PageQuery query) {
        // MP分页查询兜底候选资源
        Page<RecommendationCandidateVO> page = new Page<>(
                query.normalizedPage(),
                query.normalizedSize()
        );
        Page<RecommendationCandidateVO> result = (Page<RecommendationCandidateVO>)
                recommendationMapper.selectFallbackPage(page, userId);

        // 拿到用户最近感兴趣的分类，用于生成推荐文案
        Map<Long, String> interestCategories = new HashMap<>();
        if (userId != null) {
            recommendationMapper.selectRecentInterests(userId, 20).forEach(interest ->
                    interestCategories.putIfAbsent(
                            interest.getCategoryId(),
                            interest.getCategoryName()
                    )
            );
        }

        // 对候选资源打分：热度0.6 + 新鲜度0.25 + 兴趣分类0.15
        List<RecommendedResourceVO> records = result.getRecords().stream()
                .map(candidate -> {
                    RecommendedResourceVO item = copy(candidate);
                    item.setRecommendationScore(round(
                            0.6 * quality(candidate, result.getRecords())
                                    + 0.25 * freshness(candidate.getPublishedAt())
                                    + 0.15 * interest(candidate)
                    ));
                    item.setSemantic(false);
                    // 生成推荐理由
                    String category = interestCategories.get(candidate.getCategoryId());
                    item.setRecommendationReason(category == null
                            ? "结合近期热度、评分与新鲜度推荐"
                            : "根据你近期关注的「" + category + "」分类推荐");
                    return item;
                })
                .toList();

        // 计算排名
        long offset = (result.getCurrent() - 1) * result.getSize();
        for (int index = 0; index < records.size(); index++) {
            records.get(index).setRank((int) offset + index + 1);
        }

        PageResult<RecommendedResourceVO> pageResult = PageResult.of(
                records,
                result.getTotal(),
                result.getCurrent(),
                result.getSize()
        );
        // 游客和登录用户分开返回提示文案
        if (userId == null) {
            return new RecommendationFeedVO(
                    pageResult,
                    "guest",
                    false,
                    "登录后会根据学习记录提供个性化推荐"
            );
        }
        return new RecommendationFeedVO(
                pageResult,
                "fallback",
                true,
                "语义向量暂不可用或个性化行为不足，已使用分类、热度和评分回退"
        );
    }

    /**
     * 分页处理 + 多样性打散
     * diversify=true：同一个分类最多只放2条，避免推荐全部是同一个分类
     */
    private PageResult<RecommendedResourceVO> toPage(
            List<RecommendedResourceVO> sorted,
            PageQuery query,
            boolean diversify) {
        List<RecommendedResourceVO> diverse = diversify ? diversify(sorted) : sorted;
        int page = (int) query.normalizedPage();
        int size = (int) query.normalizedSize();
        int from = Math.min(diverse.size(), (page - 1) * size);
        int to = Math.min(diverse.size(), from + size);
        List<RecommendedResourceVO> records = new ArrayList<>(diverse.subList(from, to));
        // 设置当前页内排名
        for (int index = 0; index < records.size(); index++) {
            records.get(index).setRank(from + index + 1);
        }
        return PageResult.of(records, diverse.size(), page, size);
    }

    /**
     * 多样性打散：同一个分类最多保留2条，防止推荐内容同质化
     */
    private List<RecommendedResourceVO> diversify(List<RecommendedResourceVO> sorted) {
        Map<Long, Integer> categoryCounts = new HashMap<>();
        List<RecommendedResourceVO> result = new ArrayList<>();
        for (RecommendedResourceVO item : sorted) {
            int count = categoryCounts.getOrDefault(item.getCategoryId(), 0);
            if (count >= 2) {
                continue;
            }
            categoryCounts.put(item.getCategoryId(), count + 1);
            result.add(item);
        }
        return result;
    }

    /**
     * 兜底链路里热度归一化
     */
    private double quality(
            RecommendationCandidateVO candidate,
            List<RecommendationCandidateVO> all) {
        double max = all.stream().mapToDouble(item -> value(item.getPopularScore())).max().orElse(1);
        return max <= 0 ? 0 : clamp(value(candidate.getPopularScore()) / max);
    }

    /**
     * 兴趣分类匹配：命中用户关注分类返回1，否则0
     */
    private double interest(RecommendationCandidateVO candidate) {
        return candidate.getInterestWeight() != null && candidate.getInterestWeight() > 0 ? 1 : 0;
    }

    /**
     * 新鲜度计算：发布时间距今越近分数越高，180天衰减到0，结果限制0~1
     */
    private double freshness(LocalDateTime publishedAt) {
        if (publishedAt == null) {
            return 0;
        }
        long days = Math.max(0, Duration.between(publishedAt, LocalDateTime.now()).toDays());
        return clamp(1.0 - days / 180.0);
    }

    /**
     * VO拷贝：把候选VO复制到推荐返回VO
     */
    private RecommendedResourceVO copy(RecommendationCandidateVO source) {
        RecommendedResourceVO target = new RecommendedResourceVO();
        target.setId(source.getId());
        target.setTitle(source.getTitle());
        target.setSummary(source.getSummary());
        target.setCategoryId(source.getCategoryId());
        target.setCategoryName(source.getCategoryName());
        target.setAuthorId(source.getAuthorId());
        target.setAuthorName(source.getAuthorName());
        target.setAttachmentName(source.getAttachmentName());
        target.setAttachmentExt(source.getAttachmentExt());
        target.setAttachmentSize(source.getAttachmentSize());
        target.setStatus(source.getStatus());
        target.setViewCount(source.getViewCount());
        target.setDownloadCount(source.getDownloadCount());
        target.setPublishedAt(source.getPublishedAt());
        target.setCreatedAt(source.getCreatedAt());
        target.setUpdatedAt(source.getUpdatedAt());
        target.setVersion(source.getVersion());
        target.setAverageRating(source.getAverageRating());
        target.setRatingCount(source.getRatingCount());
        target.setFavoriteCount(source.getFavoriteCount());
        target.setReviewLikeCount(source.getReviewLikeCount());
        target.setPopularScore(source.getPopularScore());
        return target;
    }

    /**
     * 通用工具：数字转long，空或者非数字返回0
     */
    private long value(Object value) {
        return value instanceof Number number ? number.longValue() : 0;
    }

    /**
     * 裁剪函数，把数值限制在 [0,1] 区间
     */
    private double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    /**
     * 保留3位小数
     */
    private double round(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }
}
