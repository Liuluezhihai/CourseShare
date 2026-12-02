package com.courseshare.log.dto;

/**
 * 操作日志指令记录DTO
 * 是切面组装完日志数据之后，传给 OperationLogService 的入参，用于保存一条审计日志
 * Java 16+ record 类型：自动生成构造器、getter、equals、hashCode、toString，简洁只读
 */
public record OperationLogCommand(
        String requestId,           // 请求链路ID，整条请求链路追踪标识
        Long userId,                // 操作人用户ID，未登录为null
        String usernameSnapshot,    // 用户名快照（保存当时的用户名，后续用户改名，日志记录不变）
        String module,              // 模块名称，来自 @OperationLog(module)
        String action,              // 操作动作，来自 @OperationLog(action)
        String httpMethod,          // HTTP方法：GET / POST / PUT / DELETE
        String uri,                 // 请求接口地址
        String ip,                  // 客户端真实IP
        int durationMs,             // 接口执行耗时，单位毫秒
        boolean success,            // 是否执行成功：true=无异常，false=抛出异常
        String errorCode,           // 错误码，业务异常会填，系统异常填INTERNAL_ERROR，成功为null
        String errorMessage,        // 异常提示信息，成功为null
        String paramsJson           // 脱敏后的接口入参JSON字符串
) {
}
