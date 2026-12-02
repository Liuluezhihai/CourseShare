package com.courseshare.common.exception;

import com.courseshare.common.api.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局统一异常处理器
 * @RestControllerAdvice：对所有@RestController接口做AOP拦截，捕获抛出的异常，统一包装返回ApiResponse
 * 作用：不再在Controller里到处写try-catch；所有异常收口，格式统一、日志统一
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 业务自定义异常 BusinessException
     * 优先取出ErrorCode里面的httpStatus、业务code、异常提示，返回给前端
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException exception) {
        ErrorCode code = exception.getErrorCode();
        return ResponseEntity.status(code.getHttpStatus())
                .body(ApiResponse.error(code.getCode(), exception.getMessage()));
    }

    /**
     * @RequestBody JSON参数校验失败（@Valid 校验DTO）
     * 只取第一个字段错误信息返回，避免一次性返回一大堆校验信息
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage() == null ? "请求参数不合法" : error.getDefaultMessage())
                .orElse(ErrorCode.VALIDATION_ERROR.getDefaultMessage());
        return badRequest(message);
    }

    /**
     * 表单、url参数绑定校验失败（@Valid 普通表单、@RequestParam绑定实体）
     */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiResponse<Void>> handleBind(BindException exception) {
        String message = exception.getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage() == null ? "请求参数不合法" : error.getDefaultMessage())
                .orElse(ErrorCode.VALIDATION_ERROR.getDefaultMessage());
        return badRequest(message);
    }

    /**
     * 其它参数类异常汇总：
     * ConstraintViolationException：@RequestParam上@NotBlank等校验
     * MissingServletRequestParameterException：缺少必传query参数
     * MissingServletRequestPartException：缺少表单文件/表单项
     * HttpMessageNotReadableException：JSON解析失败（格式错、类型不对）
     */
    @ExceptionHandler({
            ConstraintViolationException.class,
            MissingServletRequestParameterException.class,
            MissingServletRequestPartException.class,
            HttpMessageNotReadableException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleRequest(Exception exception) {
        return ResponseEntity.status(ErrorCode.VALIDATION_ERROR.getHttpStatus())
                .body(ApiResponse.error(ErrorCode.VALIDATION_ERROR.getCode(), "请求参数不合法"));
    }

    /**
     * 文件上传大小超出配置上限
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleFileSize(MaxUploadSizeExceededException exception) {
        return ResponseEntity.status(ErrorCode.FILE_REJECTED.getHttpStatus())
                .body(ApiResponse.error(ErrorCode.FILE_REJECTED.getCode(), "附件超过允许的大小"));
    }

    /**
     * 数据库约束异常：唯一索引冲突、外键引用、非空约束
     * 只打warn日志，不把底层SQL、数据库报错抛给前端（安全）
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleIntegrity(DataIntegrityViolationException exception) {
        log.warn("Database integrity conflict", exception);
        return ResponseEntity.status(ErrorCode.DATA_CONFLICT.getHttpStatus())
                .body(ApiResponse.error(ErrorCode.DATA_CONFLICT.getCode(), "数据已存在或仍被其他数据引用"));
    }

    /**
     * 资源不存在：访问不存在的接口路径、静态资源
     * 注意：和SpaController区分，SpaController提前拦截了前端history路由，不会走到这里
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(NoResourceFoundException exception) {
        return ResponseEntity.status(ErrorCode.NOT_FOUND.getHttpStatus())
                .body(ApiResponse.error(ErrorCode.NOT_FOUND.getCode(), ErrorCode.NOT_FOUND.getDefaultMessage()));
    }

    /**
     * 兜底捕获：所有上面没有匹配到的未知异常（空指针、数据库异常等系统异常）
     * 打印error级完整堆栈日志，前端只返回友好提示，不暴露堆栈
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception exception, HttpServletRequest request) {
        log.error("Unhandled exception for {} {}", request.getMethod(), request.getRequestURI(), exception);
        return ResponseEntity.status(ErrorCode.INTERNAL_ERROR.getHttpStatus())
                .body(ApiResponse.error(ErrorCode.INTERNAL_ERROR.getCode(), ErrorCode.INTERNAL_ERROR.getDefaultMessage()));
    }

    /**
     * 工具方法：统一构造400参数错误响应，减少重复代码
     */
    private ResponseEntity<ApiResponse<Void>> badRequest(String message) {
        return ResponseEntity.status(ErrorCode.VALIDATION_ERROR.getHttpStatus())
                .body(ApiResponse.error(ErrorCode.VALIDATION_ERROR.getCode(), message));
    }
}
