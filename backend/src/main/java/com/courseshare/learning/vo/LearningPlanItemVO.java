package com.courseshare.learning.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学习计划条目VO
 * 代表一个学习计划里面的单条资源项，在 LearningPlanDetailVO 的 items 数组里使用
 */
@Data
public class LearningPlanItemVO {
    // 计划条目主键id（learning_plan_item表主键）
    private Long id;
    // 关联资源id
    private Long resourceId;
    // 资源标题，前端展示用，避免前端再去查资源
    private String title;
    // 排序序号，用来控制计划内资源展示顺序（对应前面 replaceItems 里的 sortOrder = index）
    private Integer sortOrder;
    // 本条计划条目是否完成（双向联动字段）
    private Boolean completed;
    // 本条条目的完成时间
    private LocalDateTime completedAt;
    // 资源是否还上架可用，true=正常，false=已下架
    private Boolean resourceAvailable;
}
