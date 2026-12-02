package com.courseshare.recommendation.controller;

import com.courseshare.auth.annotation.RequirePermission;
import com.courseshare.common.api.ApiResponse;
import com.courseshare.log.annotation.OperationLog;
import com.courseshare.recommendation.service.RecommendationRebuildService;
import com.courseshare.recommendation.vo.EmbeddingStatusVO;
import com.courseshare.recommendation.vo.RebuildAcceptedVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台推荐管理接口
 * 只对管理员开放，用于向量索引重建任务的触发与状态查询
 */
@RestController
@RequestMapping("/api/admin/recommendations")
public class AdminRecommendationController {

    private final RecommendationRebuildService rebuildService;

    public AdminRecommendationController(RecommendationRebuildService rebuildService) {
        this.rebuildService = rebuildService;
    }

    /**
     * 触发全量向量重建任务
     * 权限：recommendation:rebuild
     * 操作日志：模块=推荐，动作=重建向量索引
     */
    @RequirePermission("recommendation:rebuild")
    @OperationLog(module = "推荐", action = "重建向量索引")
    @PostMapping("/rebuild-embeddings")
    public ApiResponse<RebuildAcceptedVO> rebuild() {
        return ApiResponse.success(rebuildService.start());
    }

    /**
     * 查询重建任务当前状态
     * 权限：recommendation:rebuild
     */
    @RequirePermission("recommendation:rebuild")
    @GetMapping("/status")
    public ApiResponse<EmbeddingStatusVO> status() {
        return ApiResponse.success(rebuildService.status());
    }
}
