package com.courseshare.recommendation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseshare.common.api.PageResult;
import com.courseshare.common.util.PageQuery;
import com.courseshare.recommendation.mapper.RankingMapper;
import com.courseshare.recommendation.vo.RankedResourceVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 排行榜服务
 * 支持不同排行维度（综合热度、下载、收藏、评分）、时间窗口（7天/30天/全部），返回带排名、说明文案的榜单
 */
@Service
public class RankingService {

    // 允许的排行维度集合：综合热度、下载数、收藏数、评分
    private static final Set<String> DIMENSIONS = Set.of("popular", "downloads", "favorites", "rating");
    // 允许的时间窗口集合：近7天、近30天、全部时间
    private static final Set<String> WINDOWS = Set.of("7d", "30d", "all");

    // 排行榜自定义Mapper，负责SQL统计查询
    private final RankingMapper rankingMapper;

    // 构造注入
    public RankingService(RankingMapper rankingMapper) {
        this.rankingMapper = rankingMapper;
    }

    /**
     * 分页查询排行榜
     * @param dimension 排行维度：popular/downloads/favorites/rating
     * @param window 时间窗口：7d/30d/all
     * @param query 分页参数（页码、每页条数）
     * @return 分页榜单结果，每条记录带上排名、窗口标识、排行说明文案
     */
    public PageResult<RankedResourceVO> page(
            String dimension,
            String window,
            PageQuery query) {
        // 规范化排行维度，非法值自动降级为默认popular（综合热度）
        String normalizedDimension = normalize(dimension, DIMENSIONS, "popular");
        // 规范化时间窗口，非法值自动降级为默认30d（近30天）
        String normalizedWindow = normalize(window, WINDOWS, "30d");

        // 根据窗口计算统计起始时间；all全部时间时dateFrom为null，SQL不做时间过滤
        LocalDateTime dateFrom = switch (normalizedWindow) {
            case "7d" -> LocalDateTime.now().minusDays(7);
            case "30d" -> LocalDateTime.now().minusDays(30);
            default -> null;
        };

        // 构造MP分页对象，拿到规范化后的页码、页大小
        Page<RankedResourceVO> page = new Page<>(
                query.normalizedPage(),
                query.normalizedSize()
        );

        // 调用mapper执行统计分页查询，返回原始分页数据（此时还没有排名）
        Page<RankedResourceVO> result = (Page<RankedResourceVO>) rankingMapper.selectRankingPage(
                page,
                normalizedDimension,
                dateFrom
        );

        // 获取当前页的数据列表
        List<RankedResourceVO> records = result.getRecords();
        // 计算当前页的偏移量：前面所有页的总条数，用来算全局排名
        long offset = (result.getCurrent() - 1) * result.getSize();

        // 遍历本页每一条，填充排名、时间窗口、排行理由文案
        for (int index = 0; index < records.size(); index++) {
            RankedResourceVO resource = records.get(index);
            // 全局排名 = 前面页数总条数 + 当前页内下标 + 1（排名从1开始）
            resource.setRank((int) offset + index + 1);
            // 标记这条榜单所属时间窗口
            resource.setWindow(normalizedWindow);
            // 生成前端展示的排行说明，例如：近 30 天下载 120 次
            resource.setRankingReason(reason(resource, normalizedDimension, normalizedWindow));
        }

        // 把MP的Page转为项目统一分页返回体PageResult
        return PageResult.from(result);
    }

    /**
     * 生成排行说明文案
     * @param resource 单条榜单VO
     * @param dimension 排行维度
     * @param window 时间窗口
     * @return 可读中文描述
     */
    private String reason(RankedResourceVO resource, String dimension, String window) {
        // 把窗口标识转成中文标签，如"7d"→"近 7 天"
        String period = windowLabel(window);
        return switch (dimension) {
            case "downloads" -> period + "下载 " + value(resource.getPeriodDownloadCount()) + " 次";
            case "favorites" -> period + "收藏 " + value(resource.getPeriodFavoriteCount()) + " 次";
            case "rating" -> period + "评分 "
                    + (resource.getPeriodAverageRating() == null
                    ? BigDecimal.ZERO
                    : resource.getPeriodAverageRating())
                    + "，共 " + value(resource.getPeriodRatingCount()) + " 人";
            default -> period + "综合热度 " + value(resource.getRankingScore());
        };
    }

    /**
     * 窗口编码转中文标签
     */
    private String windowLabel(String window) {
        return switch (window) {
            case "7d" -> "近 7 天";
            case "30d" -> "近 30 天";
            default -> "全部时间";
        };
    }

    /**
     * Long类型空值兜底：null转为0
     */
    private long value(Long value) {
        return value == null ? 0 : value;
    }

    /**
     * BigDecimal空值兜底，去除末尾多余0，避免 5.0 这种展示
     */
    private String value(BigDecimal value) {
        return value == null ? "0" : value.stripTrailingZeros().toPlainString();
    }

    /**
     * 参数规范化工具：转小写，校验是否在允许集合内，不在则返回默认值
     * @param value 原始入参
     * @param allowed 合法值集合
     * @param fallback 兜底默认值
     * @return 校验后的合法参数
     */
    private String normalize(String value, Set<String> allowed, String fallback) {
        String normalized = value == null ? fallback : value.toLowerCase(Locale.ROOT);
        return allowed.contains(normalized) ? normalized : fallback;
    }
}
