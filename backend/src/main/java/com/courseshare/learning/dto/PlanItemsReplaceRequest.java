package com.courseshare.learning.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 全量替换学习计划内条目请求DTO
 * 对应接口：PUT /api/me/plans/{planId}/items
 * 作用：用传入的资源ID列表，覆盖替换计划中原有的全部学习项
 */
public record PlanItemsReplaceRequest(
        // 资源ID列表，不允许传null；可以传空列表（清空计划所有条目）
        @NotNull(message = "请提供计划资源列表")
        // 限制计划内资源上限，防止单计划资源过多，控制数据规模
        @Size(max = 100, message = "单个计划最多包含 100 个资源")
        // 【重点】@Valid 嵌套校验，会对List里面每一个元素执行校验；@NotNull 禁止列表里面出现null元素
        List<@Valid @NotNull(message = "资源 ID 不能为空") Long> resourceIds,
        // 【重点】乐观锁版本号，必填，用来防止多端同时修改计划造成覆盖丢失
        @NotNull(message = "请提供计划版本")
        @Min(value = 0, message = "计划版本不合法")
        Integer version
) {
}
