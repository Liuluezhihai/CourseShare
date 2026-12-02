package com.courseshare.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 全局业务错误码枚举
 * 每个枚举项绑定三层信息：HTTP状态码、业务编码、默认提示文案
 * 配合 BusinessException、全局异常处理器、ApiResponse 一起使用
 */
public enum ErrorCode {
    SUCCESS(HttpStatus.OK, "SUCCESS", "成功"),
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "请求参数不合法"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "请先登录"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "FORBIDDEN", "没有执行该操作的权限"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "NOT_FOUND", "请求的资源不存在"),
    STATE_CONFLICT(HttpStatus.CONFLICT, "STATE_CONFLICT", "当前状态不允许执行该操作"),
    VERSION_CONFLICT(HttpStatus.CONFLICT, "VERSION_CONFLICT", "数据已被其他操作修改，请刷新后重试"),
    DATA_CONFLICT(HttpStatus.CONFLICT, "DATA_CONFLICT", "数据约束冲突"),
    FILE_REJECTED(HttpStatus.BAD_REQUEST, "FILE_REJECTED", "附件不符合上传要求"),
    TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_REQUESTS", "请求过于频繁，请稍后再试"),
    EXTERNAL_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "EXTERNAL_UNAVAILABLE", "外部服务暂时不可用，请稍后再试"),
    REQUEST_ERROR(HttpStatus.BAD_REQUEST, "REQUEST_ERROR", "请求格式不正确"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "系统繁忙，请稍后重试");

    // HTTP标准状态码（400/401/403/404/500...）
    private final HttpStatus httpStatus;
    // 业务字符串编码，给前端判断分支逻辑（重点！不要用数字）
    private final String code;
    // 默认提示文本，可在抛异常时自定义覆盖
    private final String defaultMessage;

    ErrorCode(HttpStatus httpStatus, String code, String defaultMessage) {
        this.httpStatus = httpStatus;
        this.code = code;
        this.defaultMessage = defaultMessage;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getCode() {
        return code;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
