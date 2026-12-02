package com.courseshare.auth.vo;

import java.util.Set;

/**
 * 当前登录用户返回VO
 * 用于向前端返回用户信息，是对外暴露的数据对象
 * 和内部模型 CurrentUser 字段一致，但职责不同：
 * CurrentUser 是服务内部上下文模型；CurrentUserVO 是接口返回给前端的载体
 * @param id 用户主键ID
 * @param username 用户名
 * @param nickname 用户昵称
 * @param email 用户邮箱
 * @param roles 角色编码集合
 * @param permissions 权限标识集合
 */
public record CurrentUserVO(
        Long id,
        String username,
        String nickname,
        String email,
        Set<String> roles,
        Set<String> permissions
) {
}
