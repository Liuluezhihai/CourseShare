package com.courseshare.common.exception;

/**
 * 业务自定义异常
 * 继承 RuntimeException（运行时异常，不需要在方法上throws声明抛出）
 * 配合全局异常处理器捕获，统一包装成 ApiResponse 返回给前端
 */
public class BusinessException extends RuntimeException {

    // 业务错误枚举对象，存放错误码、默认提示信息
    private final ErrorCode errorCode;

    /**
     * 使用枚举自带的默认提示信息构造异常
     * @param errorCode 错误码枚举
     */
    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getDefaultMessage());
        this.errorCode = errorCode;
    }

    /**
     * 使用枚举错误码 + 自定义提示文案（覆盖枚举默认message）
     * @param errorCode 错误码枚举
     * @param message 自定义错误描述
     */
    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
