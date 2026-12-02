package com.courseshare.recommendation.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 向量索引异步调度服务
 * 把资源向量同步、删除任务丢到后台线程池异步执行，避免CMS编辑资源时同步阻塞主请求
 * 实现DisposableBean：Spring容器关闭时优雅关闭线程池
 */
@Service
public class RecommendationIndexService implements DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(RecommendationIndexService.class);
    // 单资源向量同步服务，实际业务逻辑执行者
    private final EmbeddingSyncService syncService;
    // 固定线程池，用来异步跑向量同步/删除任务
    private final ExecutorService executor;

    // 构造方法：注入同步服务，初始化线程池
    public RecommendationIndexService(EmbeddingSyncService syncService) {
        this.syncService = syncService;
        // 自定义线程工厂，给线程命名、设置为守护线程
        ThreadFactory factory = new ThreadFactory() {
            // 线程编号计数器，原子类保证线程安全
            private final AtomicInteger index = new AtomicInteger();

            @Override
            public Thread newThread(Runnable runnable) {
                // 线程命名：recommendation-index-1、recommendation-index-2，方便日志排查
                Thread thread = new Thread(runnable, "recommendation-index-" + index.incrementAndGet());
                // 设置守护线程：JVM退出时不需要等这个线程执行完
                thread.setDaemon(true);
                return thread;
            }
        };
        // 创建固定大小线程池，核心线程数=2，最多同时并发2个向量任务
        this.executor = Executors.newFixedThreadPool(2, factory);
    }

    /**
     * 异步调度单个资源向量同步（增量模式 force=false）
     * @param resourceId 资源ID
     */
    public void scheduleSync(Long resourceId) {
        // 提交任务到线程池，后台执行 sync，增量模式，有变更才重新生成向量
        executor.submit(() -> syncService.sync(resourceId, false));
    }

    /**
     * 批量异步调度多个资源同步
     * @param resourceIds 资源ID列表
     */
    public void scheduleSync(List<Long> resourceIds) {
        if (resourceIds == null) {
            return;
        }
        // 遍历每个id，逐个提交异步任务
        resourceIds.forEach(this::scheduleSync);
    }

    /**
     * 异步调度向量删除任务：删除资源对应的Qdrant向量+MySQL台账
     * @param resourceId 资源ID
     */
    public void scheduleDelete(Long resourceId) {
        executor.submit(() -> syncService.remove(resourceId));
    }

    /**
     * Spring销毁回调，容器关闭时执行
     */
    @Override
    public void destroy() {
        // 关闭线程池，不再接收新任务
        executor.shutdown();
        log.info("Recommendation index executor stopped");
    }
}
