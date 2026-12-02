package com.courseshare.auth.model;

import java.util.Set;

/**
 * 当前登录用户上下文模型
 * Java Record，用于在服务内部传递已解析的登录用户信息
 * @param id 用户主键ID
 * @param username 用户名
 * @param nickname 用户昵称
 * @param email 用户邮箱
 * @param roles 用户角色集合
 * @param permissions 用户权限标识集合
 */
public record CurrentUser(
        Long id,
        String username,
        String nickname,
        String email,
        Set<String> roles,
        Set<String> permissions
) {
    /**
     * 判断用户是否拥有指定权限
     * @param permission 权限标识字符串
     * @return true：拥有该权限；false：无该权限
     */
    public boolean hasPermission(String permission) {
        return permissions.contains(permission);
    }

    /**
     * 判断用户是否拥有指定角色
     * @param role 角色标识字符串
     * @return true：拥有该角色；false：无该角色
     */
    public boolean hasRole(String role) {
        return roles.contains(role);
    }
}
