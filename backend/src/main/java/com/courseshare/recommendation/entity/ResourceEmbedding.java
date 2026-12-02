package com.courseshare.recommendation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.courseshare.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 资源向量同步状态表
 * 用来跟踪每一条课程资源的Embedding生成、Qdrant入库状态，是重建任务的状态底座
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("cms_resource_embedding")
public class ResourceEmbedding extends BaseEntity {

    // 主键：和业务资源主键一致，手动输入，不自增
    @TableId(type = IdType.INPUT)
    private Long resourceId;
    // 资源文本内容哈希，用来判断内容有没有变更，避免重复向量化
    private String contentHash;
    // 生成该向量使用的模型名称，例如BGE-M3
    private String embeddingModel;
    // 向量维度
    private Integer dimensions;
    // 存入的Qdrant集合名
    private String qdrantCollection;
    // 状态标识：比如PENDING / SUCCESS / FAILED
    private String status;
    // 失败时记录错误信息
    private String errorMessage;
    // 上一次尝试向量化的时间
    private LocalDateTime lastAttemptAt;
    // 成功同步到Qdrant的时间
    private LocalDateTime syncedAt;
}
