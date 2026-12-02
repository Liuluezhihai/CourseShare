package com.courseshare.common.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 实体基类
 * 所有数据库实体继承它，统一自带创建时间、更新时间字段
 * 借助 MyBatis-Plus 自动填充功能，不用每次业务代码手动 set 时间
 */
@Data
public abstract class BaseEntity {

    /**
     * 创建时间：仅插入时自动填充
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 更新时间：插入、更新时都会自动填充
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
