package com.courseshare.recommendation.service;

import com.courseshare.recommendation.client.EmbeddingClient;
import com.courseshare.recommendation.client.QdrantClient;
import com.courseshare.recommendation.mapper.RecommendationMapper;
import com.courseshare.recommendation.mapper.ResourceEmbeddingMapper;
import com.courseshare.recommendation.vo.EmbeddingStatusVO;
import com.courseshare.recommendation.vo.RebuildAcceptedVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 向量全量重建服务
 * 管理员手动触发全量重建向量索引，和日常增量异步调度（RecommendationIndexService）互相独立
 * 单线程串行执行重建，防止并发压垮Embedding与Qdrant；维护重建进度、状态、防重复执行
 */
@Service
public class RecommendationRebuildService implements DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(RecommendationRebuildService.class);

    // 资源Mapper，用来查询所有已发布资源id列表
    private final RecommendationMapper recommendationMapper;
    // 向量台账Mapper，统计各状态数量、查询单条台账状态
    private final ResourceEmbeddingMapper embeddingMapper;
    // 真正执行单条向量同步逻辑的服务
    private final EmbeddingSyncService syncService;
    // Embedding客户端，读取模型配置、判断是否就绪
    private final EmbeddingClient embeddingClient;
    // Qdrant客户端，读取集合配置、判断是否就绪
    private final QdrantClient qdrantClient;

    // 单线程执行器：重建任务串行跑，同一时间只处理一个重建任务
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "recommendation-rebuild");
        thread.setDaemon(true);
        return thread;
    });

    // 标记是否正在重建，原子布尔，用来防止重复提交重建任务
    private final AtomicBoolean rebuilding = new AtomicBoolean();
    // 重建过程已经处理完成的资源数量（成功/失败都算处理完）
    private final AtomicInteger processed = new AtomicInteger();
    // 重建里面失败的资源计数
    private final AtomicInteger failed = new AtomicInteger();

    // 上一次重建任务开始时间
    private volatile LocalDateTime lastStartedAt;
    // 上一次重建任务结束时间
    private volatile LocalDateTime lastCompletedAt;
    // 当前这一轮重建总资源数量
    private volatile int rebuildTotal;

    // 构造注入所有依赖
    public RecommendationRebuildService(
            RecommendationMapper recommendationMapper,
            ResourceEmbeddingMapper embeddingMapper,
            EmbeddingSyncService syncService,
            EmbeddingClient embeddingClient,
            QdrantClient qdrantClient) {
        this.recommendationMapper = recommendationMapper;
        this.embeddingMapper = embeddingMapper;
        this.syncService = syncService;
        this.embeddingClient = embeddingClient;
        this.qdrantClient = qdrantClient;
    }

    /**
     * 启动全量重建接口
     * @return 重建是否受理、总数量、提示文案
     */
    public RebuildAcceptedVO start() {
        // 查询所有已发布资源id
        List<Long> ids = recommendationMapper.selectPublishedResourceIds();
        // 校验：Embedding和Qdrant是否配置就绪
        if (!syncService.configured()) {
            return new RebuildAcceptedVO(false, ids.size(), "AI Embeddings 或 Qdrant 未配置");
        }
        // CAS：如果当前不在重建，把rebuilding置为true；如果正在重建，直接拒绝
        if (!rebuilding.compareAndSet(false, true)) {
            return new RebuildAcceptedVO(false, ids.size(), "已有重建任务正在执行");
        }
        // 初始化本轮重建统计变量
        rebuildTotal = ids.size();
        processed.set(0);
        failed.set(0);
        lastStartedAt = LocalDateTime.now();
        // 把重建任务提交到单线程池后台执行，start方法立刻返回给前端
        executor.submit(() -> runRebuild(ids));
        return new RebuildAcceptedVO(true, ids.size(), "向量重建任务已启动");
    }

    /**
     * 查询向量索引整体状态（前端状态面板展示）
     * 返回：配置状态、重建中标记、各个状态台账数量、模型维度集合、进度信息
     */
    public EmbeddingStatusVO status() {
        EmbeddingStatusVO status = new EmbeddingStatusVO();
        status.setAiConfigured(embeddingClient.configured());
        status.setQdrantConfigured(qdrantClient.configured());
        status.setRebuilding(rebuilding.get());
        // 已发布资源总数
        status.setTotalPublished(recommendationMapper.selectPublishedResourceIds().size());
        // 台账中SYNCED/PENDING/FAILED数量，从MySQL统计
        status.setSyncedCount(embeddingMapper.countByStatus(EmbeddingSyncService.SYNCED));
        status.setPendingCount(embeddingMapper.countByStatus(EmbeddingSyncService.PENDING));
        status.setFailedCount(embeddingMapper.countByStatus(EmbeddingSyncService.FAILED));
        // 当前使用的模型、维度、Qdrant集合名
        status.setEmbeddingModel(embeddingClient.model());
        status.setDimensions(embeddingClient.dimensions());
        status.setCollection(qdrantClient.collection());
        // 重建时间记录
        status.setLastStartedAt(lastStartedAt);
        status.setLastCompletedAt(lastCompletedAt);
        // 当前重建进度
        status.setProcessed(processed.get());
        status.setRebuildTotal(rebuildTotal);
        status.setRebuildFailed(failed.get());
        return status;
    }

    /**
     * 重建核心逻辑：串行遍历所有资源，force=true强制同步
     */
    private void runRebuild(List<Long> ids) {
        try {
            // 如果存在模型/维度不匹配的存量记录 → 重建Qdrant集合（清空旧向量）
            if (syncService.modelMismatchCount() > 0) {
                syncService.recreateCollection();
            }
            // 循环逐个资源同步
            for (Long id : ids) {
                try {
                    // force=true：强制重建，跳过哈希、版本校验，一定会走一次向量生成+upsert
                    syncService.sync(id, true);
                    // 同步完成后，查询这条台账最终状态，如果是FAILED，失败计数+1
                    if (EmbeddingSyncService.FAILED.equals(currentStatus(id))) {
                        failed.incrementAndGet();
                    }
                } catch (RuntimeException exception) {
                    // sync本身抛出异常，失败计数+1
                    failed.incrementAndGet();
                    log.warn("Recommendation rebuild failed for resource {}", id, exception);
                } finally {
                    // 无论成功失败，已处理数量+1
                    processed.incrementAndGet();
                }
            }
        } catch (RuntimeException exception) {
            // 外层大异常（比如recreateCollection报错），剩下没处理的全部算作失败
            failed.addAndGet(Math.max(1, ids.size() - processed.get()));
            log.error("Recommendation collection rebuild failed", exception);
        } finally {
            // 标记重建结束，记录结束时间，释放重建锁
            lastCompletedAt = LocalDateTime.now();
            rebuilding.set(false);
        }
    }

    /**
     * 查询单个资源台账的状态
     */
    private String currentStatus(Long resourceId) {
        var embedding = embeddingMapper.selectById(resourceId);
        return embedding == null ? null : embedding.getStatus();
    }

    /**
     * Spring容器销毁时关闭重建线程池
     */
    @Override
    public void destroy() {
        executor.shutdown();
    }
}
