package com.courseshare.assistant.controller;

import com.courseshare.assistant.dto.AiChatRequest;
import com.courseshare.assistant.dto.AiChatResponse;
import com.courseshare.assistant.service.AiChatService;
import com.courseshare.auth.annotation.RequireAuth;
import com.courseshare.auth.service.CurrentUserService;
import com.courseshare.common.api.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI对话控制器
 */
@RestController
@RequestMapping("/api/resources/{resourceId}/ai-chat")
public class AiChatController {

    // AI对话业务服务
    private final AiChatService chatService;
    // 当前登录用户服务，用于获取登录用户信息
    private final CurrentUserService currentUserService;

    /**
     * 构造注入
     * @param chatService AI对话业务服务
     * @param currentUserService 当前登录用户服务
     */
    public AiChatController(AiChatService chatService, CurrentUserService currentUserService) {
        this.chatService = chatService;
        this.currentUserService = currentUserService;
    }

    /**
     * AI对话接口
     * @param resourceId 关联资源ID
     * @param request AI对话请求DTO，开启参数校验
     * @param servletRequest http请求对象，用于解析用户登录信息
     * @return 统一返回包装对象，携带AI对话结果
     */
    @RequireAuth
    @PostMapping
    public ApiResponse<AiChatResponse> chat(
            @PathVariable Long resourceId,
            @Valid @RequestBody AiChatRequest request,
            HttpServletRequest servletRequest) {
        // 获取当前登录用户id，调用业务层处理对话
        return ApiResponse.success(chatService.chat(
                currentUserService.require(servletRequest).id(),
                resourceId,
                request
        ));
    }
}
