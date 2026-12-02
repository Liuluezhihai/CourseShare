package com.courseshare.learning.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 局部更新学习计划内单个条目的请求DTO
 * 对应接口：PATCH /api/me/plans/{planId}/items/{resourceId}
 * 作用：只修改某一条计划项的完成状态，不改动整个计划其他内容
 */
public record PlanItemUpdateRequest(
        // 计划项完成状态，必填：true代表已完成，false代表未完成
        @NotNull(message = "请提供计划项完成状态")
        Boolean completed,
        // 【重点】乐观锁版本号，必填，防止多端并发修改计划产生覆盖
        @NotNull(message = "请提供计划版本")
        @Min(value = 0, message = "计划版本不合法")
        Integer version
) {
}
