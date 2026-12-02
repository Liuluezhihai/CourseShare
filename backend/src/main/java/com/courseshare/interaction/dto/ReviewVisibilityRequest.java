package com.courseshare.interaction.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 管理员修改评价可见状态的请求DTO
 * Java Record，用于接收后台管理接口的入参
 */
public record ReviewVisibilityRequest(
        @NotNull(message = "请指定评价显示状态")
        Boolean visible
) {
}
