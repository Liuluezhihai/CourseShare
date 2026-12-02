package com.courseshare.recommendation.service;

import com.courseshare.recommendation.client.EmbeddingClient;
import com.courseshare.recommendation.client.QdrantClient;
import com.courseshare.recommendation.entity.ResourceEmbedding;
import com.courseshare.recommendation.mapper.ResourceEmbeddingMapper;
import com.courseshare.resource.mapper.CmsArticleMapper;
import com.courseshare.resource.vo.ResourceDetailVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Map;

/**
 * 单资源向量同步服务
 * 负责单个课程资源的文本组装、哈希校验、向量化、写入Qdrant，同步维护ResourceEmbedding台账状态
 */
@Service
public class EmbeddingSyncService {

    public static final String PENDING = "PENDING";
    public static final String SYNCED = "SYNCED";
    public static final String FAILED = "FAILED";
    // 文本截断上限，避免超长文本传给Embedding模型
    private static final int CONTENT_LIMIT = 6000;
    private static final Logger log = LoggerFactory.getLogger(EmbeddingSyncService.class);

    private final CmsArticleMapper articleMapper;
    private final ResourceEmbeddingMapper embeddingMapper;
    private final EmbeddingClient embeddingClient;
    private final QdrantClient qdrantClient;

    public EmbeddingSyncService(
            CmsArticleMapper articleMapper,
            ResourceEmbeddingMapper embeddingMapper,
            EmbeddingClient embeddingClient,
            QdrantClient qdrantClient) {
        this.articleMapper = articleMapper;
        this.embeddingMapper = embeddingMapper;
        this.embeddingClient = embeddingClient;
        this.qdrantClient = qdrantClient;
    }

    /**
     * 判断向量链路整体是否可用（Embedding服务 + Qdrant都就绪）
     */
    public boolean configured() {
        return embeddingClient.configured() && qdrantClient.configured();
    }

    /**
     * 同步单个资源向量
     * @param resourceId 资源ID
     * @param force 是否强制刷新，true时跳过哈希/版本校验，直接重新生成
     */
    public void sync(Long resourceId, boolean force) {
        // 读取资源详情，第二个参数一般代表读取已发布内容
        ResourceDetailVO article = articleMapper.selectResourceDetail(resourceId, true);
        if (article == null) {
            // 资源不存在，清理Qdrant向量和台账记录
            remove(resourceId);
            return;
        }
        // 组装用于向量化的文本
        String text = embeddingText(article);
        // 计算SHA256内容指纹
        String hash = hash(text);
        ResourceEmbedding existing = embeddingMapper.selectById(resourceId);

        // 【核心跳过逻辑】不强制更新，并且全部条件命中：
        // 状态已同步、内容哈希没变、模型、维度、Qdrant集合都和当前配置一致 → 直接跳过，不重复调用Embedding
        if (!force
                && existing != null
                && SYNCED.equals(existing.getStatus())
                && hash.equals(existing.getContentHash())
                && embeddingClient.model().equals(existing.getEmbeddingModel())
                && embeddingClient.dimensions() == existing.getDimensions()
                && qdrantClient.collection().equals(existing.getQdrantCollection())) {
            return;
        }
        // 向量链路未配置，标记失败
        if (!configured()) {
            markFailed(resourceId, "AI Embeddings 或 Qdrant 未配置");
            return;
        }

        // 标记为处理中
        markPending(resourceId, hash);
        try {
            // 调用EmbeddingClient生成向量
            double[] vector = embeddingClient.embed(text);
            // 写入Qdrant，附带payload业务元数据
            qdrantClient.upsert(
                    resourceId,
                    vector,
                    Map.of(
                            "resourceId", resourceId,
                            "categoryId", article.getCategoryId(),
                            "publishedAt", article.getPublishedAt() == null
                                    ? ""
                                    : article.getPublishedAt().toString(),
                            "status", article.getStatus()
                    )
            );
            // 成功，更新台账状态为SYNCED
            markSynced(resourceId);
        } catch (RuntimeException exception) {
            // 异常捕获，标记失败并打日志
            markFailed(resourceId, exception.getMessage());
            log.warn("Resource embedding sync failed for resource {}", resourceId, exception);
        }
    }

    /**
     * 删除资源对应的向量：删Qdrant点位，再删MySQL台账
     */
    public void remove(Long resourceId) {
        try {
            qdrantClient.delete(resourceId);
        } catch (RuntimeException exception) {
            log.warn("Qdrant point removal failed for resource {}", resourceId, exception);
        } finally {
            embeddingMapper.deleteById(resourceId);
        }
    }

    /**
     * 重建Qdrant集合（交给QdrantClient实现删库新建）
     */
    public void recreateCollection() {
        qdrantClient.recreateCollection();
    }

    /**
     * 查询模型/维度不匹配的记录总数，给状态接口统计用
     */
    public long modelMismatchCount() {
        return embeddingMapper.countModelMismatch(
                embeddingClient.model(),
                embeddingClient.dimensions()
        );
    }

    /**
     * 拼接向量化文本：标题 + 摘要 + 截断后的正文，控制上限6000字符
     */
    private String embeddingText(ResourceDetailVO article) {
        String content = article.getContent() == null ? "" : article.getContent();
        if (content.length() > CONTENT_LIMIT) {
            content = content.substring(0, CONTENT_LIMIT);
        }
        return (article.getTitle() == null ? "" : article.getTitle())
                + "\n"
                + (article.getSummary() == null ? "" : article.getSummary())
                + "\n"
                + content;
    }

    /**
     * SHA-256哈希计算，用于识别内容变更
     */
    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(value.getBytes(StandardCharsets.UTF_8))
            );
        } catch (Exception exception) {
            throw new IllegalStateException("无法计算资源内容哈希", exception);
        }
    }

    /**
     * 标记为PENDING：写入新版本哈希、模型、维度、集合信息，更新最后尝试时间
     */
    private void markPending(Long resourceId, String hash) {
        LocalDateTime now = LocalDateTime.now();
        ResourceEmbedding embedding = embeddingMapper.selectById(resourceId);
        if (embedding == null) {
            embedding = new ResourceEmbedding();
            embedding.setResourceId(resourceId);
            embedding.setCreatedAt(now);
        }
        embedding.setContentHash(hash);
        embedding.setEmbeddingModel(embeddingClient.model());
        embedding.setDimensions(embeddingClient.dimensions());
        embedding.setQdrantCollection(qdrantClient.collection());
        embedding.setStatus(PENDING);
        embedding.setErrorMessage(null);
        embedding.setLastAttemptAt(now);
        embedding.setUpdatedAt(now);
        // 先查一次，判断插入还是更新
        if (embeddingMapper.selectById(resourceId) == null) {
            embeddingMapper.insert(embedding);
        } else {
            embeddingMapper.updateById(embedding);
        }
    }

    /**
     * 标记成功：状态SYNCED，填充syncedAt同步时间，清空错误信息
     */
    private void markSynced(Long resourceId) {
        ResourceEmbedding embedding = embeddingMapper.selectById(resourceId);
        if (embedding == null) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        embedding.setStatus(SYNCED);
        embedding.setErrorMessage(null);
        embedding.setSyncedAt(now);
        embedding.setUpdatedAt(now);
        embeddingMapper.updateById(embedding);
    }

    /**
     * 标记失败：状态FAILED，截断保存错误信息，更新最后尝试时间
     */
    private void markFailed(Long resourceId, String message) {
        LocalDateTime now = LocalDateTime.now();
        ResourceEmbedding embedding = embeddingMapper.selectById(resourceId);
        if (embedding == null) {
            embedding = new ResourceEmbedding();
            embedding.setResourceId(resourceId);
            embedding.setContentHash("");
            embedding.setEmbeddingModel(embeddingClient.model());
            embedding.setDimensions(Math.max(0, embeddingClient.dimensions()));
            embedding.setQdrantCollection(qdrantClient.collection());
            embedding.setCreatedAt(now);
        }
        embedding.setStatus(FAILED);
        embedding.setErrorMessage(message == null ? "未知错误" : message.substring(0, Math.min(500, message.length())));
        embedding.setLastAttemptAt(now);
        embedding.setUpdatedAt(now);
        if (embeddingMapper.selectById(resourceId) == null) {
            embeddingMapper.insert(embedding);
        } else {
            embeddingMapper.updateById(embedding);
        }
    }
}
