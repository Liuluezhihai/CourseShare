package com.courseshare.learning.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 学习计划详情VO
 * 继承 LearningPlanVO，额外带上计划内条目列表，用于【查看单个学习计划详情】接口返回
 */
@Data
// 继承父类的equals和hashCode，callSuper=true：比较时会把父类字段一起纳入对比
@EqualsAndHashCode(callSuper = true)
public class LearningPlanDetailVO extends LearningPlanVO {
    // 计划里面的资源条目集合（每一条就是计划里的一个学习资源）
    private List<LearningPlanItemVO> items;
}
