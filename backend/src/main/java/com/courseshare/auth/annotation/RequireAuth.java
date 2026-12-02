package com.courseshare.auth.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 登录鉴权注解
 * 标记该接口方法需要用户登录后才能访问，由拦截器/AOP识别该注解做登录校验
 */
// 注解作用目标：仅能标注在方法上
@Target(ElementType.METHOD)
// 注解保留策略：运行时保留，程序运行时可以通过反射读取这个注解
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireAuth {
}
