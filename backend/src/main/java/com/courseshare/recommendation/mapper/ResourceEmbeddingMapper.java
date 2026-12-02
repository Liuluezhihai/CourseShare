package com.courseshare.recommendation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.courseshare.recommendation.entity.ResourceEmbedding;
import org.apache.ibatis.annotations.Param;

/**
 * 资源向量同步状态表Mapper
 * 继承BaseMapper，自带基础CRUD，额外增加统计查询，用于重建任务进度统计
 */
public interface ResourceEmbeddingMapper extends BaseMapper<ResourceEmbedding> {

    /**
     * 统计模型/维度不匹配的记录数量
     * 用于检测存量向量和当前配置的模型、维度不一致，需要重建
     */
    long countModelMismatch(
            @Param("embeddingModel") String embeddingModel,
            @Param("dimensions") int dimensions
    );

    /**
     * 按状态统计数量（PENDING / SUCCESS / FAILED）
     * status接口用来展示重建任务进度
     */
    long countByStatus(@Param("status") String status);
}
