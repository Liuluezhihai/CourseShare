package com.courseshare.auth.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 权限校验注解
 * 标记接口方法需要拥有指定权限才可以访问，由拦截器或者AOP识别并完成权限判断
 */
// 注解作用目标：仅能标注在方法上
@Target(ElementType.METHOD)
// 注解保留策略：运行时保留，运行阶段可以通过反射读取注解信息
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission {
    /**
     * 需要具备的权限标识
     */
    String value();
}
