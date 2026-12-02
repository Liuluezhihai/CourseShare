package com.courseshare.auth.controller;

import com.courseshare.auth.annotation.RequireAuth;
import com.courseshare.auth.dto.LoginRequest;
import com.courseshare.auth.dto.RegisterRequest;
import com.courseshare.auth.service.AuthService;
import com.courseshare.auth.vo.CurrentUserVO;
import com.courseshare.common.api.ApiResponse;
import com.courseshare.log.annotation.OperationLog;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证模块控制器
 * 负责用户注册、登录、登出、获取当前用户、开通创作者权限等认证相关接口
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    // 认证业务服务
    private final AuthService authService;

    /**
     * 构造注入 AuthService
     * @param authService 认证业务层对象
     */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * 用户注册接口
     * @param request 注册请求参数DTO，@Valid开启参数校验
     * @return 统一响应，201 Created
     */
    @OperationLog(module = "认证", action = "注册")
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<Void>> register(@Valid @RequestBody RegisterRequest request) {
        // 调用业务层执行注册逻辑
        authService.register(request);
        // 返回成功响应，HTTP状态码201（资源创建成功）
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success());
    }

    /**
     * 用户登录接口
     * @param request 登录请求参数DTO，@Valid开启参数校验
     * @param servletRequest Http原生请求对象，用于获取请求信息、写入token等
     * @return 统一响应，携带当前用户信息VO（含token）
     */
    @OperationLog(module = "认证", action = "登录")
    @PostMapping("/login")
    public ApiResponse<CurrentUserVO> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest) {
        // 调用业务层登录，返回用户信息包装成统一结果
        return ApiResponse.success(authService.login(request, servletRequest));
    }

    /**
     * 用户退出登录接口
     * @RequireAuth 注解：校验必须携带有效登录凭证
     * @param request Http原生请求对象，用于获取token执行失效
     * @return 204 NoContent，无返回体
     */
    @RequireAuth
    @OperationLog(module = "认证", action = "退出")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        // 业务层执行登出，销毁token/会话
        authService.logout(request);
        // 返回204，成功但是不携带响应数据
        return ResponseEntity.noContent().build();
    }

    /**
     * 获取当前登录用户信息接口
     * @RequireAuth 注解：必须登录才能访问
     * @param request Http原生请求对象，解析token拿到用户
     * @return 统一响应，携带当前用户信息VO
     */
    @RequireAuth
    @GetMapping("/me")
    public ApiResponse<CurrentUserVO> me(HttpServletRequest request) {
        // 获取当前登录用户信息并返回
        return ApiResponse.success(authService.current(request));
    }

    /**
     * 开通创作者功能接口
     * @RequireAuth 注解：必须登录
     * @param request Http原生请求对象，解析当前登录用户
     * @return 更新后的用户信息VO
     */
    @RequireAuth
    @OperationLog(module = "认证", action = "开通创作功能")
    @PostMapping("/author/enable")
    public ApiResponse<CurrentUserVO> enableAuthor(HttpServletRequest request) {
        // 业务层给当前用户开启创作者权限
        return ApiResponse.success(authService.enableAuthor(request));
    }
}
