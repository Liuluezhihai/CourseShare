package com.courseshare.common.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * BCrypt密码哈希生成工具
 * 本地运行main方法，直接生成加密后的密码串，用于初始化账号、写测试数据
 */
public final class PasswordHashGenerator {
    // 工具类，禁止实例化
    private PasswordHashGenerator() {
    }

    public static void main(String[] args) {
        // 如果启动时传参数，就用传入的密码；不传默认 "password"
        String password = args.length > 0 ? args[0] : "password";
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        // 输出BCrypt哈希串，存到数据库里
        System.out.println(encoder.encode(password));
    }
}
