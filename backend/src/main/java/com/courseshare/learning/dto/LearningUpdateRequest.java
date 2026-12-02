package com.courseshare.learning.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 手动更新学习记录的请求DTO
 * 用户手动修改学习状态、学习时长、笔记；version用于乐观锁防并发覆盖
 */
public record LearningUpdateRequest(
        // 学习状态：限制取值1~3，例如1未开始、2学习中、3已完成；不传则不修改状态
        @Min(value = 1, message = "学习状态不合法")
        @Max(value = 3, message = "学习状态不合法")
        Integer status,
        // 累计学习秒数，不能是负数；不传则不修改时长
        @Min(value = 0, message = "学习时长不能为负数")
        Long learningSeconds,
        // 学习笔记，最大20000字符，大容量满足长笔记需求；不传则不修改笔记
        @Size(max = 20_000, message = "笔记不能超过 20,000 个字符")
        String note,
        // 【重点】乐观锁版本号，必须携带，防止多人/多端同时编辑覆盖数据
        @NotNull(message = "请提供学习记录版本")
        @Min(value = 0, message = "学习记录版本不合法")
        Integer version
) {
}
