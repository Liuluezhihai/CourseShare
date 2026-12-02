package com.courseshare.common.util;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 获取客户端真实IP工具类
 * 适配网关、反向代理（Nginx）场景，读取 X-Forwarded-For 头
 */
public final class ClientIp {
    // 私有构造，禁止new实例，工具类
    private ClientIp() {
    }

    public static String resolve(HttpServletRequest request) {
        // X-Forwarded-For：标准代理头，经过多层代理时格式：客户端IP,代理1IP,代理2IP
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            // 取第一个，就是原始客户端IP
            return forwarded.split(",")[0].trim();
        }
        // 没有代理头，直接用tomcat拿到的远端地址
        return request.getRemoteAddr();
    }
}
