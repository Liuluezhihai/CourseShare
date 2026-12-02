package com.courseshare.learning.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 学习心跳上报请求DTO
 * 前端定时上报本次学习时长，用于累加学习进度
 */
public record HeartbeatRequest(
        // 不允许为空，必须携带时长
        @NotNull(message = "请提供本次学习秒数")
        // 最小1秒，防止传0或者负数，恶意刷时长
        @Min(value = 1, message = "单次心跳至少为 1 秒")
        // 最大60秒，和前端心跳轮询间隔对齐，防止前端卡顿一次性上报超大时长
        @Max(value = 60, message = "单次心跳最多计入 60 秒")
        Integer seconds
) {
}
