package com.courseshare.learning.vo;

import lombok.Data;

/**
 * 学习汇总统计VO
 * 用于首页/学习看板，一次性返回用户各项学习统计数据，对应 LearningService.summary()
 */
@Data
public class LearningSummaryVO {
    // 用户全部资源累计学习总时长，单位：秒
    private Long totalLearningSeconds;
    // 状态为【待学 WISH】的资源数量
    private Long wishCount;
    // 状态为【学习中 IN_PROGRESS】的资源数量
    private Long inProgressCount;
    // 状态为【已完成 COMPLETED】的资源数量
    private Long completedCount;
    // 进行中的学习计划数量（active：未结束、还在推进的计划）
    private Long activePlanCount;
}
