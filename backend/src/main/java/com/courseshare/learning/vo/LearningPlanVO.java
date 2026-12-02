package com.courseshare.learning.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 学习计划简要VO（用于计划列表页）
 * 存放计划摘要信息，不带内部条目items；详情页使用继承它的 LearningPlanDetailVO
 */
@Data
public class LearningPlanVO {
    // 学习计划主键id
    private Long id;
    // 计划名称，例如“Java入门30天计划”
    private String name;
    // 目标完成日期（计划截止日）
    private LocalDate targetDate;
    // 计划状态：比如 0未开始、1进行中、2已完成
    private Integer status;
    // 乐观锁版本号，更新计划信息、替换条目时用来并发控制
    private Integer version;
    // 计划里面总条目数量（总资源数）
    private Long itemCount;
    // 计划里面已经完成的条目数量
    private Long completedCount;
    // 进度百分比，后端直接算好返回前端，不用前端自己计算
    private Integer progress;
    // 是否逾期：true代表当前日期已经超过targetDate，但是计划还没全部完成
    private Boolean overdue;
    // 计划创建时间
    private LocalDateTime createdAt;
    // 计划最后修改时间（改名、增删条目、状态变更都会更新）
    private LocalDateTime updatedAt;
}
