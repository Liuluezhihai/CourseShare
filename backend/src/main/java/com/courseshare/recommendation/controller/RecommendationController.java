package com.courseshare.recommendation.controller;

import com.courseshare.auth.model.CurrentUser;
import com.courseshare.auth.service.CurrentUserService;
import com.courseshare.common.api.ApiResponse;
import com.courseshare.common.util.PageQuery;
import com.courseshare.recommendation.service.RecommendationService;
import com.courseshare.recommendation.vo.RecommendationFeedVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 个性化推荐流接口
 * 面向普通用户，返回首页推荐feed
 */
@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;
    private final CurrentUserService currentUserService;

    public RecommendationController(
            RecommendationService recommendationService,
            CurrentUserService currentUserService) {
        this.recommendationService = recommendationService;
        this.currentUserService = currentUserService;
    }

    /**
     * 获取推荐流
     * @param query 分页参数
     * @param request http请求对象，用于提取登录用户信息
     */
    @GetMapping
    public ApiResponse<RecommendationFeedVO> feed(
            @ModelAttribute PageQuery query,
            HttpServletRequest request) {
        // 可选加载用户：未登录时currentUser为null
        CurrentUser currentUser = currentUserService.loadOptional(request);
        return ApiResponse.success(
                recommendationService.feed(
                        currentUser == null ? null : currentUser.id(),
                        query
                )
        );
    }
}
