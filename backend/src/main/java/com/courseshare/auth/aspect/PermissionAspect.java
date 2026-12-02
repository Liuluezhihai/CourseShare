package com.courseshare.auth.aspect;

import com.courseshare.auth.annotation.RequireAuth;
import com.courseshare.auth.annotation.RequirePermission;
import com.courseshare.auth.model.CurrentUser;
import com.courseshare.auth.service.CurrentUserService;
import com.courseshare.common.exception.BusinessException;
import com.courseshare.common.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 权限切面类
 * 使用AOP环绕通知，拦截带有@RequireAuth、@RequirePermission注解的方法，完成登录校验和权限校验
 */
@Aspect
// 切面执行顺序，数字越小优先级越高，这里权限校验优先执行
@Order(1)
public class PermissionAspect {

    // 获取当前登录用户的服务
    private final CurrentUserService currentUserService;

    /**
     * 构造注入
     * @param currentUserService 当前用户服务
     */
    public PermissionAspect(CurrentUserService currentUserService) {
        this.currentUserService = currentUserService;
    }

    /**
     * 环绕通知：拦截标记@RequireAuth的方法，校验用户是否登录
     * @param joinPoint 连接点，代表被拦截的目标方法
     * @param requireAuth 捕获到的@RequireAuth注解实例
     * @return 目标方法执行后的返回结果
     * @throws Throwable 抛出目标方法或者校验过程中产生的异常
     */
    @Around("@annotation(requireAuth)")
    public Object requireAuthentication(ProceedingJoinPoint joinPoint, RequireAuth requireAuth) throws Throwable {
        // 校验登录状态，未登录会直接抛出未登录异常
        currentUserService.require(currentRequest());
        // 放行，执行原Controller方法
        return joinPoint.proceed();
    }

    /**
     * 环绕通知：拦截标记@RequirePermission的方法，登录+权限双重校验
     * @param joinPoint 连接点，代表被拦截的目标方法
     * @param requirePermission 捕获到的@RequirePermission注解实例
     * @return 目标方法执行后的返回结果
     * @throws Throwable 抛出目标方法或者校验过程中产生的异常
     */
    @Around("@annotation(requirePermission)")
    public Object requirePermission(ProceedingJoinPoint joinPoint, RequirePermission requirePermission) throws Throwable {
        // 先校验登录，拿到当前登录用户信息
        CurrentUser user = currentUserService.require(currentRequest());
        // 判断用户是否拥有注解上指定的权限标识
        if (!user.hasPermission(requirePermission.value())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        // 校验通过，放行执行原方法
        return joinPoint.proceed();
    }

    /**
     * 从请求上下文获取当前HttpServletRequest对象
     * @return 当前请求对象
     */
    private HttpServletRequest currentRequest() {
        // 从RequestContextHolder取出请求属性，强转为Servlet相关对象
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }
        // 拿不到请求上下文，判定为未登录
        throw new BusinessException(ErrorCode.UNAUTHORIZED);
    }
}
