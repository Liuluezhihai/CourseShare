package com.courseshare.interaction.controller;

import com.courseshare.auth.annotation.RequireAuth;
import com.courseshare.auth.model.CurrentUser;
import com.courseshare.auth.service.CurrentUserService;
import com.courseshare.common.api.ApiResponse;
import com.courseshare.common.api.PageResult;
import com.courseshare.common.util.PageQuery;
import com.courseshare.interaction.dto.ReviewSaveRequest;
import com.courseshare.interaction.service.ReviewService;
import com.courseshare.interaction.vo.MyReviewVO;
import com.courseshare.interaction.vo.ReviewFeedVO;
import com.courseshare.interaction.vo.ReviewVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 评价模块控制器（interaction互动模块）
 * 功能：查看资源评价列表、发布/修改评价、删除评价、点赞/取消点赞、查看我发布的评价
 */
@RestController
@RequestMapping("/api")
public class ReviewController {

    // 评价业务服务（父容器Bean）
    private final ReviewService reviewService;
    // 当前登录用户获取服务（父容器Bean）
    private final CurrentUserService currentUserService;

    /**
     * 构造注入依赖
     * @param reviewService 评价业务层
     * @param currentUserService 当前登录用户服务
     */
    public ReviewController(ReviewService reviewService, CurrentUserService currentUserService) {
        this.reviewService = reviewService;
        this.currentUserService = currentUserService;
    }

    /**
     * 获取某个资源的评价信息流（公开接口，不需要强制登录）
     * @param id 资源id
     * @param query 分页参数
     * @param request 请求对象，用来尝试加载可选登录用户
     * @return 评价信息流封装VO，包含分页评价列表、当前用户是否点赞标记等
     */
    @GetMapping("/resources/{id}/reviews")
    public ApiResponse<ReviewFeedVO> feed(
            @PathVariable Long id,
            @ModelAttribute PageQuery query,
            HttpServletRequest request) {
        // loadOptional：可选加载用户，未登录返回null，不抛异常
        CurrentUser current = currentUserService.loadOptional(request);
        // 如果当前用户是审核管理员（拥有review:moderate权限），可以看到被隐藏的评价
        boolean includeHidden = current != null && current.hasPermission("review:moderate");
        return ApiResponse.success(reviewService.feed(
                id,
                current == null ? null : current.id(),
                includeHidden,
                query
        ));
    }

    /**
     * 发布/修改评价
     * @RequireAuth：必须登录
     * @param id 资源id
     * @param body 评价提交参数（内容、评分等），@Valid开启参数校验
     * @param request 请求对象
     * @return 保存后的评价VO
     */
    @RequireAuth
    @PutMapping("/resources/{id}/review")
    public ApiResponse<ReviewVO> save(
            @PathVariable Long id,
            @Valid @RequestBody ReviewSaveRequest body,
            HttpServletRequest request) {
        return ApiResponse.success(reviewService.save(id, currentUserService.require(request).id(), body));
    }

    /**
     * 删除自己的评价
     * @RequireAuth：必须登录
     * @param id 评价id
     * @param request 请求对象
     * @return 无数据成功响应
     */
    @RequireAuth
    @DeleteMapping("/resources/{id}/review")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        reviewService.delete(id, currentUserService.require(request).id());
        return ApiResponse.success();
    }

    /**
     * 给评价点赞
     * @RequireAuth：必须登录
     * @param id 评价id
     * @param request 请求对象
     * @return 无数据成功响应
     */
    @RequireAuth
    @PutMapping("/reviews/{id}/like")
    public ApiResponse<Void> like(@PathVariable Long id, HttpServletRequest request) {
        reviewService.like(id, currentUserService.require(request).id());
        return ApiResponse.success();
    }

    /**
     * 取消评价点赞
     * @RequireAuth：必须登录
     * @param id 评价id
     * @param request 请求对象
     * @return 无数据成功响应
     */
    @RequireAuth
    @DeleteMapping("/reviews/{id}/like")
    public ApiResponse<Void> unlike(@PathVariable Long id, HttpServletRequest request) {
        reviewService.unlike(id, currentUserService.require(request).id());
        return ApiResponse.success();
    }

    /**
     * 分页查询【我发布的全部评价】
     * 内部调用require，强制登录，没有写@RequireAuth注解
     * @param query 分页参数
     * @param request 请求对象
     * @return 分页结果，MyReviewVO是我的评价视图对象
     */
    @GetMapping("/me/reviews")
    public ApiResponse<PageResult<MyReviewVO>> mine(
            @ModelAttribute PageQuery query,
            HttpServletRequest request) {
        return ApiResponse.success(reviewService.myPage(currentUserService.require(request).id(), query));
    }
}
