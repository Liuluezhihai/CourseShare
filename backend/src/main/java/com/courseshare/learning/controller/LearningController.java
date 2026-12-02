package com.courseshare.learning.controller;

import com.courseshare.auth.service.CurrentUserService;
import com.courseshare.common.api.ApiResponse;
import com.courseshare.common.api.PageResult;
import com.courseshare.learning.dto.HeartbeatRequest;
import com.courseshare.learning.dto.LearningResourceQuery;
import com.courseshare.learning.dto.LearningUpdateRequest;
import com.courseshare.learning.service.LearningService;
import com.courseshare.learning.vo.LearningResourceVO;
import com.courseshare.learning.vo.LearningSummaryVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学习进度控制器
 * 路径统一前缀 /api/me/learning，都是【当前登录用户】的学习数据，属于个人私有数据
 */
@RestController
@RequestMapping("/api/me/learning")
public class LearningController {

    private final LearningService learningService;
    private final CurrentUserService currentUserService;

    public LearningController(
            LearningService learningService,
            CurrentUserService currentUserService) {
        this.learningService = learningService;
        this.currentUserService = currentUserService;
    }

    /**
     * 获取学习统计汇总
     * 例如：累计学习时长、已学资源数量等，返回 LearningSummaryVO
     */
    @GetMapping("/summary")
    public ApiResponse<LearningSummaryVO> summary(HttpServletRequest request) {
        return ApiResponse.success(
                learningService.summary(currentUserService.require(request).id())
        );
    }

    /**
     * 分页查询我有学习记录的资源列表
     * @ModelAttribute：GET请求，查询参数绑定到 LearningResourceQuery
     */
    @GetMapping("/resources")
    public ApiResponse<PageResult<LearningResourceVO>> resources(
            @ModelAttribute LearningResourceQuery query,
            HttpServletRequest request) {
        return ApiResponse.success(
                learningService.page(currentUserService.require(request).id(), query)
        );
    }

    /**
     * 查看某一条资源的学习详情
     */
    @GetMapping("/{resourceId}")
    public ApiResponse<LearningResourceVO> detail(
            @PathVariable Long resourceId,
            HttpServletRequest request) {
        return ApiResponse.success(
                learningService.detail(currentUserService.require(request).id(), resourceId)
        );
    }

    /**
     * 更新该资源的学习记录（如修改进度、笔记、标记等）
     * @Valid 开启请求体校验
     */
    @PutMapping("/{resourceId}")
    public ApiResponse<LearningResourceVO> update(
            @PathVariable Long resourceId,
            @Valid @RequestBody LearningUpdateRequest body,
            HttpServletRequest request) {
        return ApiResponse.success(
                learningService.update(
                        currentUserService.require(request).id(),
                        resourceId,
                        body
                )
        );
    }

    /**
     * 删除这条学习记录（清空自己的学习进度）
     */
    @DeleteMapping("/{resourceId}")
    public ApiResponse<Void> delete(
            @PathVariable Long resourceId,
            HttpServletRequest request) {
        learningService.delete(currentUserService.require(request).id(), resourceId);
        return ApiResponse.success();
    }

    /**
     * 学习心跳上报（核心接口）
     * 用户在线观看学习时，前端定时轮询上报观看时长、进度，用来续更学习记录
     */
    @PostMapping("/{resourceId}/heartbeat")
    public ApiResponse<LearningResourceVO> heartbeat(
            @PathVariable Long resourceId,
            @Valid @RequestBody HeartbeatRequest body,
            HttpServletRequest request) {
        return ApiResponse.success(
                learningService.heartbeat(
                        currentUserService.require(request).id(),
                        resourceId,
                        body
                )
        );
    }
}
