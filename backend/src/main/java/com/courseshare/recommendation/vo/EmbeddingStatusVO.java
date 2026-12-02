package com.courseshare.recommendation.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 向量嵌入任务状态VO
 * 用于前端查看向量化、Qdrant同步重建任务的运行状态与进度指标
 */
@Data
public class EmbeddingStatusVO {
    // AI向量模型是否配置就绪
    private boolean aiConfigured;
    // Qdrant向量库是否配置就绪
    private boolean qdrantConfigured;
    // 是否正在执行全量重建任务
    private boolean rebuilding;
    // 已发布资源总数
    private long totalPublished;
    // 已经成功同步到向量库的资源数量
    private long syncedCount;
    // 待向量化、待同步的资源数量
    private long pendingCount;
    // 向量化/同步失败的资源数量
    private long failedCount;
    // 当前使用的嵌入模型名称
    private String embeddingModel;
    // 向量维度
    private Integer dimensions;
    // Qdrant对应的集合名称
    private String collection;
    // 上一次重建任务开始时间
    private LocalDateTime lastStartedAt;
    // 上一次重建任务完成时间
    private LocalDateTime lastCompletedAt;
    // 当前重建批次已处理数量
    private Integer processed;
    // 本次重建任务总目标数量
    private Integer rebuildTotal;
    // 本次重建任务失败数量
    private Integer rebuildFailed;
}
