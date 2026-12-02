package com.courseshare.learning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.courseshare.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 学习计划数据库实体，对应表 learning_plan
 * 继承 BaseEntity，一般自带 createTime、updateTime、deleted 等公共字段
 */
@Data
// 继承父类，callSuper=true：equals、hashCode纳入父类字段
@EqualsAndHashCode(callSuper = true)
// 指定映射数据库表名
@TableName("learning_plan")
public class LearningPlan extends BaseEntity {

    // 主键，自增ID
    @TableId(type = IdType.AUTO)
    private Long id;
    // 归属用户ID，用来做数据隔离，只能访问自己的计划
    private Long userId;
    // 计划名称
    private String name;
    // 计划目标截止日期，只存年月日
    private LocalDate targetDate;
    // 计划状态：1/2/3，对应进行中、已完成、已归档等
    private Integer status;
    // 【重点】MyBatis-Plus乐观锁注解，自动实现版本号控制
    @Version
    private Integer version;
}
