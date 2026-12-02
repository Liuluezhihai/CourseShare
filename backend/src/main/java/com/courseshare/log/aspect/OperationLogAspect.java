package com.courseshare.log.aspect;

import com.courseshare.auth.model.CurrentUser;
import com.courseshare.auth.service.CurrentUserService;
import com.courseshare.common.exception.BusinessException;
import com.courseshare.common.exception.ErrorCode;
import com.courseshare.common.util.ClientIp;
import com.courseshare.log.annotation.OperationLog;
import com.courseshare.log.dto.OperationLogCommand;
import com.courseshare.log.service.LogParamsSerializer;
import com.courseshare.log.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 操作日志切面 AOP
 * 拦截打上 @OperationLog 注解的Controller方法，自动采集信息、保存操作审计日志
 */
@Aspect
// Order=0：切面执行优先级，数字越小越先执行；这里想让日志切面比其他切面更早切入
@Order(0)
public class OperationLogAspect {

    private static final Logger log = LoggerFactory.getLogger(OperationLogAspect.class);

    // 当前登录用户服务，用来拿登录人信息
    private final CurrentUserService currentUserService;
    // 操作日志保存服务，负责入库
    private final OperationLogService operationLogService;
    // 参数序列化工具：把接口入参转字符串，存入日志（会做脱敏，比如密码不打印）
    private final LogParamsSerializer paramsSerializer;

    // 构造注入依赖
    public OperationLogAspect(
            CurrentUserService currentUserService,
            OperationLogService operationLogService,
            LogParamsSerializer paramsSerializer) {
        this.currentUserService = currentUserService;
        this.operationLogService = operationLogService;
        this.paramsSerializer = paramsSerializer;
    }

    /**
     * 环绕通知：@Around 可以在方法执行【之前+之后+异常】都捕获
     * 切点：带有 @OperationLog 注解的方法
     * @param joinPoint 连接点，代表被拦截的目标方法
     * @param operationLog 拿到方法上的注解对象，读取module、action
     */
    @Around("@annotation(operationLog)")
    public Object around(ProceedingJoinPoint joinPoint, OperationLog operationLog) throws Throwable {
        // 记录方法开始时间戳，用来计算耗时
        long started = System.currentTimeMillis();
        try {
            // 执行目标Controller方法
            Object result = joinPoint.proceed();
            // 正常执行成功，记录日志，异常传null
            record(joinPoint, operationLog, started, null);
            // 返回接口结果给前端
            return result;
        } catch (Throwable throwable) {
            // 方法抛出异常，照样记录日志（标记失败、保存异常信息）
            record(joinPoint, operationLog, started, throwable);
            // 继续向上抛出异常，不吞异常
            throw throwable;
        }
    }

    /**
     * 组装日志对象、调用日志存储服务
     * @param joinPoint 连接点
     * @param annotation 注解
     * @param started 开始时间
     * @param throwable 异常，成功则为null
     */
    private void record(ProceedingJoinPoint joinPoint, OperationLog annotation, long started, Throwable throwable) {
        // 获取当前Http请求对象
        HttpServletRequest request = currentRequest();
        // 非web请求（比如定时任务）没有request，直接放弃记录
        if (request == null) {
            return;
        }
        try {
            // 从token里加载当前登录用户（查不到返回null，允许游客）
            CurrentUser user = currentUserService.loadOptional(request);
            // 区分业务异常 / 系统未知异常
            ErrorCode errorCode = throwable instanceof BusinessException businessException
                    ? businessException.getErrorCode()
                    : throwable == null ? null : ErrorCode.INTERNAL_ERROR;
            // 异常消息
            String message = throwable == null ? null : throwable.getMessage();

            // 构建日志传输对象
            OperationLogCommand command = new OperationLogCommand(
                    // 请求唯一ID，链路追踪用
                    String.valueOf(request.getAttribute("requestId")),
                    // 用户id、用户名（未登录为null）
                    user == null ? null : user.id(),
                    user == null ? null : user.username(),
                    // 注解上的模块、操作名称
                    annotation.module(),
                    annotation.action(),
                    // 请求方式：GET / POST / PUT
                    request.getMethod(),
                    // 请求接口路径 /api/xxx
                    request.getRequestURI(),
                    // 解析客户端真实IP
                    ClientIp.resolve(request),
                    // 接口耗时，单位ms；防止溢出，限制最大值
                    (int) Math.min(Integer.MAX_VALUE, System.currentTimeMillis() - started),
                    // 是否执行成功：true=无异常
                    throwable == null,
                    // 错误码
                    errorCode == null ? null : errorCode.getCode(),
                    // 异常信息
                    message,
                    // 序列化接口入参（脱敏后的参数）
                    paramsSerializer.serialize(joinPoint.getArgs())
            );
            // 交给日志服务保存（一般异步入库，不阻塞主流程）
            operationLogService.record(command);
        } catch (Exception exception) {
            // 【日志落库本身失败，不能影响主业务】只打error日志，不抛出
            log.error("操作日志落库失败", exception);
        }
    }

    /**
     * 从请求上下文拿到HttpServletRequest
     * RequestContextHolder：Spring提供，基于ThreadLocal保存当前请求
     */
    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }
        return null;
    }
}
