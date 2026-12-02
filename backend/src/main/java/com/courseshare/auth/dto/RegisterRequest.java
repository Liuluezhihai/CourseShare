package com.courseshare.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 用户注册请求DTO
 * Java Record，纯数据载体，自动生成构造、getter、equals、hashCode、toString
 * @param username 用户名
 * @param password 密码
 * @param nickname 用户昵称
 * @param email 邮箱
 * @param enableAuthor 是否直接开通创作者功能
 */
public record RegisterRequest(
        // 用户名：不能为空；只能是字母、数字、下划线，长度4~30位
        @NotBlank(message = "请输入用户名")
        @Pattern(regexp = "^[A-Za-z0-9_]{4,30}$", message = "用户名需为 4-30 位字母、数字或下划线")
        String username,
        // 密码：不能为空；长度限制8~32位
        @NotBlank(message = "请输入密码")
        @Size(min = 8, max = 32, message = "密码长度需为 8-32 位")
        String password,
        // 昵称：不能为空；最大50字符
        @NotBlank(message = "请输入昵称")
        @Size(max = 50, message = "昵称不能超过 50 个字符")
        String nickname,
        // 邮箱：符合邮箱格式；最大100字符
        @Email(message = "邮箱格式不正确")
        @Size(max = 100, message = "邮箱不能超过 100 个字符")
        String email,
        // 是否开通创作者：Boolean类型，可以为null（非必填），由业务层判断默认值
        Boolean enableAuthor
) {
}
