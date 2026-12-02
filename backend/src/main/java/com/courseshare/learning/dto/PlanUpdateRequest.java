package com.courseshare.learning.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * 修改学习计划基础信息的请求DTO
 * 对应接口：PUT /api/me/plans/{planId}
 * 只修改计划本身的名称、截止日期、状态，不修改计划里面的资源条目
 */
public record PlanUpdateRequest(
        // 计划名称，必填，不能是空或者纯空格
        @NotBlank(message = "请填写计划名称")
        // 限制名称最大长度，防止超出数据库字段长度
        @Size(max = 100, message = "计划名称不能超过 100 个字符")
        String name,
        // 目标截止日期，可选；传null代表移除截止时间
        LocalDate targetDate,
        // 计划状态，必填，限定取值范围1~3，例如：进行中、已完成、已归档
        @NotNull(message = "请选择计划状态")
        @Min(value = 1, message = "计划状态不合法")
        @Max(value = 3, message = "计划状态不合法")
        Integer status,
        // 【重点】乐观锁版本号，必填，用来防止多端并发修改计划，覆盖数据
        @NotNull(message = "请提供计划版本")
        @Min(value = 0, message = "计划版本不合法")
        Integer version
) {
}
