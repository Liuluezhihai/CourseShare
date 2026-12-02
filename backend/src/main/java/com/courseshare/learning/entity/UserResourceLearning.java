package com.courseshare.learning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.courseshare.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户资源学习记录实体，对应表 user_resource_learning
 * 记录单个用户对单个资源的学习进度、笔记、时长，和学习计划相互独立
 */
@Data
// 继承父实体，equals、hashCode包含父类公共字段（创建时间、更新时间、逻辑删除等）
@EqualsAndHashCode(callSuper = true)
// 映射数据库表名
@TableName("user_resource_learning")
public class UserResourceLearning extends BaseEntity {

    // 自增主键
    @TableId(type = IdType.AUTO)
    private Long id;
    // 用户ID，数据隔离，每个用户只能操作自己的学习记录
    private Long userId;
    // 学习资源ID，关联资源表
    private Long resourceId;
    // 学习状态：1未开始、2学习中、3已完成，和LearningUpdateRequest里status取值对应
    private Integer status;
    // 累计学习总秒数，心跳接口会持续累加这个值
    private Long learningSeconds;
    // 用户自己写的学习笔记
    private String note;
    // 最近一次学习时间，每次心跳上报、手动更新都会刷新这个时间
    private LocalDateTime lastStudiedAt;
    // 完成时间，标记为已完成时赋值；未完成时为null
    private LocalDateTime completedAt;
    // 【重点】MyBatis-Plus乐观锁注解，用于手动更新学习记录时防并发覆盖
    @Version
    private Integer version;
}
