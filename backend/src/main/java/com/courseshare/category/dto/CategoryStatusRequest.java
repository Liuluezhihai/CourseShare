package com.courseshare.category.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 分类状态修改请求DTO
 * 专门用于PATCH局部更新：只修改启用/禁用状态，不改动名称、描述、排序等其他字段
 * @param status 分类状态：0禁用，1启用
 * @param version 版本号，乐观锁，防止并发修改覆盖
 */
public record CategoryStatusRequest(
        @NotNull(message = "请提供分类状态")
        @Min(value = 0, message = "分类状态不合法")
        @Max(value = 1, message = "分类状态不合法")
        Integer status,
        @NotNull(message = "请提供数据版本")
        Integer version
) {
}
