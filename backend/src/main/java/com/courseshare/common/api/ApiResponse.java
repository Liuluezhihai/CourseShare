package com.courseshare.common.api;

import org.slf4j.MDC;

/**
 * 统一接口返回包装类（Java 16+ Record 写法）
 * 所有Controller接口统一返回该结构，规范前端响应格式
 * @param code 响应码：SUCCESS代表成功，业务异常码代表各类失败
 * @param message 提示信息，用于前端展示/调试
 * @param data 响应业务数据，泛型，成功时承载返回体；失败一般为null
 * @param requestId 请求追踪ID，从MDC获取，用于链路追踪、日志排查问题
 */
public record ApiResponse<T>(String code, String message, T data, String requestId) {

    /**
     * 成功响应：携带业务数据
     * @param data 返回给前端的业务对象（树形VO、分页对象、实体等）
     * @return 统一包装成功结果，自动带上requestId
     */
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>("SUCCESS", "成功", data, currentRequestId());
    }

    /**
     * 成功响应：无返回数据（新增、删除、状态修改这类void操作）
     * @return data为null的成功包装
     */
    public static ApiResponse<Void> success() {
        return new ApiResponse<>("SUCCESS", "成功", null, currentRequestId());
    }

    /**
     * 失败响应：自定义错误码+错误提示
     * @param code 业务错误码（如 VALIDATION_ERROR、VERSION_CONFLICT、NOT_FOUND）
     * @param message 错误描述文案
     * @return data为null的失败包装，携带追踪ID
     */
    public static ApiResponse<Void> error(String code, String message) {
        return new ApiResponse<>(code, message, null, currentRequestId());
    }

    /**
     * 私有工具方法：从MDC上下文取出当前请求链路ID
     * MDC（Mapped Diagnostic Context）：SLF4J日志埋点工具，在拦截器/过滤器提前放入requestId
     * @return 存在则返回requestId，不存在返回空字符串，避免null
     */
    private static String currentRequestId() {
        String requestId = MDC.get("requestId");
        return requestId == null ? "" : requestId;
    }
}
