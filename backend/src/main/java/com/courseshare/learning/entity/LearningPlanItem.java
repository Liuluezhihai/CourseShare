package com.courseshare.learning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.courseshare.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 学习计划条目实体，对应表 learning_plan_item
 * 一条学习计划可以包含多条学习条目，一条条目代表计划里的一个学习资源
 */
@Data
// 继承父实体，equals、hashCode包含父类公共字段（创建时间、更新时间、逻辑删除等）
@EqualsAndHashCode(callSuper = true)
// 映射数据库表名
@TableName("learning_plan_item")
public class LearningPlanItem extends BaseEntity {

    // 自增主键
    @TableId(type = IdType.AUTO)
    private Long id;
    // 外键：所属学习计划ID，关联 learning_plan.id
    private Long planId;
    // 资源ID，关联资源主表
    private Long resourceId;
    // 【重点】资源标题快照：保存加入计划那一刻的资源标题
    // 防止原资源标题后续修改，历史计划里显示错乱，做快照冗余
    private String resourceTitleSnapshot;
    // 排序序号，用来控制计划内资源展示顺序，前端拖动排序时修改该字段
    private Integer sortOrder;
    // 完成标记：0未完成，1已完成
    private Integer completed;
    // 完成时间，只有标记为已完成时才赋值；未完成时为null
    private LocalDateTime completedAt;
}
