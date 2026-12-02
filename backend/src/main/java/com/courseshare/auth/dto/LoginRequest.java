package com.courseshare.auth.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求DTO
 * 使用Java Record，自动生成构造器、getter、equals、hashCode、toString
 * @param username 用户名
 * @param password 密码
 */
public record LoginRequest(
        // 非空校验：不能为null、不能是空字符串、不能全空格；校验失败提示：请输入用户名
        @NotBlank(message = "请输入用户名") String username,
        // 非空校验：不能为null、不能是空字符串、不能全空格；校验失败提示：请输入密码
        @NotBlank(message = "请输入密码") String password
) {
}
