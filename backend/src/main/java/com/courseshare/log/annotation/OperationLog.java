package com.courseshare.log.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解
 * 标记在Controller方法上，配合AOP切面自动记录用户操作日志
 */
// 注解只能加在【方法】上
@Target(ElementType.METHOD)
// 运行时保留，AOP才能通过反射读取这个注解信息
@Retention(RetentionPolicy.RUNTIME)
public @interface OperationLog {
    /**
     * 模块名称，例如：学习计划、学习记录、资源管理
     */
    String module();
    /**
     * 操作动作，例如：新增计划、修改笔记、标记完成、删除学习记录
     */
    String action();
}
