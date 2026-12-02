package com.courseshare.log.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作审计日志数据库实体
 * 对应表 sys_operation_log，保存AOP切面收集的接口操作记录
 */
@Data
@TableName("sys_operation_log")
public class OperationLog {
    // 自增主键
    @TableId(type = IdType.AUTO)
    private Long id;
    // 请求链路追踪ID
    private String requestId;
    // 操作人用户ID，未登录则为null
    private Long userId;
    // 用户名快照，记录操作发生那一刻的用户名，不受后续改名影响
    private String usernameSnapshot;
    // 业务模块（来自注解 @OperationLog）
    private String module;
    // 操作动作（来自注解 @OperationLog）
    private String action;
    // HTTP 请求方法：GET / POST / PUT / DELETE
    private String httpMethod;
    // 请求接口URI
    private String uri;
    // 客户端IP地址
    private String ip;
    // 接口耗时，单位ms
    private Integer durationMs;
    // 是否成功：1成功，0失败（数据库一般存数字，方便索引筛选）
    private Integer success;
    // 错误编码，业务异常/系统异常才有值
    private String errorCode;
    // 异常简要信息
    private String errorMessage;
    // 脱敏后的入参JSON字符串
    private String paramsJson;
    // 这条日志入库时间，也就是操作发生时间
    private LocalDateTime createdAt;
}
