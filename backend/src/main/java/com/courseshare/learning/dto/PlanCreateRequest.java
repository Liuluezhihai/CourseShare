package com.courseshare.learning.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * 创建学习计划入参DTO
 * 对应接口：POST /api/me/plans
 */
public record PlanCreateRequest(
        // 计划名称：@NotBlank 禁止null、空字符串、纯空格
        @NotBlank(message = "请填写计划名称")
        // 限制名称最大长度，防止数据库字段超长
        @Size(max = 100, message = "计划名称不能超过 100 个字符")
        String name,
        // 目标截止日期，无校验注解，属于可选字段；不传则该计划无截止时间
        LocalDate targetDate
) {
}
