package com.courseshare.interaction.controller;

import com.courseshare.auth.annotation.RequirePermission;
import com.courseshare.common.api.ApiResponse;
import com.courseshare.interaction.dto.ReviewVisibilityRequest;
import com.courseshare.interaction.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台评价管理接口 Controller
 * 管理员用于控制评价的可见状态（显示/隐藏评价）
 */
@RestController
// 接口统一前缀：/api/admin/reviews，属于管理员接口
@RequestMapping("/api/admin/reviews")
public class AdminReviewController {

    // 评价业务服务，来自父容器的Bean
    private final ReviewService reviewService;

    /**
     * 构造注入评价服务
     * @param reviewService 评价业务层
     */
    public AdminReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    /**
     * 修改评价可见状态
     * @RequirePermission("review:moderate") 权限注解，由PermissionAspect切面拦截校验
     * @param id 评价主键id
     * @param body 请求体，携带visible布尔值（是否可见）
     * @return 统一返回体，无返回数据
     */
    @RequirePermission("review:moderate")
    @PatchMapping("/{id}/visibility")
    public ApiResponse<Void> visibility(
            @PathVariable Long id, // 路径变量：评价id
            @Valid @RequestBody ReviewVisibilityRequest body) { // @Valid：开启JSR380参数校验，校验ReviewVisibilityRequest内部字段
        reviewService.setVisibility(id, body.visible());
        return ApiResponse.success();
    }
}
