package com.courseshare.auth.interceptor;

import com.courseshare.auth.service.CurrentUserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 认证拦截器
 * Spring MVC 拦截器，在Controller执行前预处理用户登录上下文
 * 区分两类接口：强制登录的个人中心接口 /api/me* 和其余普通接口
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    /**
     * 个人私有接口前缀，匹配 /api/me 以及其子路径
     */
    private static final String PRIVATE_ME_PREFIX = "/api/me";

    /**
     * 当前用户上下文服务，负责解析token、加载用户信息、校验登录
     */
    private final CurrentUserService currentUserService;

    /**
     * 构造注入 CurrentUserService
     * @param currentUserService 用户上下文服务
     */
    public AuthInterceptor(CurrentUserService currentUserService) {
        this.currentUserService = currentUserService;
    }

    /**
     * 前置拦截方法，Controller方法执行之前调用
     * @param request Http请求对象
     * @param response Http响应对象
     * @param handler 处理器（对应即将执行的Controller方法）
     * @return true：放行后续流程；false：中断请求
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 截取去掉上下文路径后的请求URI，方便匹配路由
        String path = request.getRequestURI().substring(request.getContextPath().length());

        // 所有 /api/me 开头的个人数据接口：强制校验必须登录，未登录直接抛异常
        // 其余接口：加载可选用户上下文（有token就解析用户，没有也不报错，匿名访问）
        if (path.equals(PRIVATE_ME_PREFIX) || path.startsWith(PRIVATE_ME_PREFIX + "/")) {
            currentUserService.require(request);
        } else {
            currentUserService.loadOptional(request);
        }
        // 校验/加载完成，放行请求
        return true;
    }
}
