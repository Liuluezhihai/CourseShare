package com.courseshare.recommendation.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户资源兴趣VO，封装用户历史行为数据，用于构建用户兴趣向量
 */
@Data
public class ResourceInterestVO {
    // 资源ID
    private Long resourceId;
    // 资源标题
    private String title;
    // 分类ID
    private Long categoryId;
    // 分类名称
    private String categoryName;
    // 行为权重，不同行为（浏览/收藏等）分配不同权重
    private Long weight;
    // 该行为最后发生时间，用于时间衰减计算
    private LocalDateTime lastActivityAt;
}
