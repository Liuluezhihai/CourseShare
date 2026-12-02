package com.courseshare.learning.controller;

import com.courseshare.auth.service.CurrentUserService;
import com.courseshare.common.api.ApiResponse;
import com.courseshare.common.api.PageResult;
import com.courseshare.learning.dto.PlanCreateRequest;
import com.courseshare.learning.dto.PlanItemUpdateRequest;
import com.courseshare.learning.dto.PlanItemsReplaceRequest;
import com.courseshare.learning.dto.PlanQuery;
import com.courseshare.learning.dto.PlanUpdateRequest;
import com.courseshare.learning.service.LearningPlanService;
import com.courseshare.learning.vo.LearningPlanDetailVO;
import com.courseshare.learning.vo.LearningPlanVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 学习计划控制器
 * 前缀 /api/me/plans，全部是当前登录用户私有学习计划，只能操作自己的计划
 */
@RestController
@RequestMapping("/api/me/plans")
public class LearningPlanController {

    private final LearningPlanService planService;
    private final CurrentUserService currentUserService;

    public LearningPlanController(
            LearningPlanService planService,
            CurrentUserService currentUserService) {
        this.planService = planService;
        this.currentUserService = currentUserService;
    }

    /**
     * 分页查询自己的学习计划列表
     */
    @GetMapping
    public ApiResponse<PageResult<LearningPlanVO>> page(
            @ModelAttribute PlanQuery query,
            HttpServletRequest request) {
        // @ModelAttribute 绑定url后面的查询参数：page、size、筛选条件等
        return ApiResponse.success(
                planService.page(currentUserService.require(request).id(), query)
        );
    }

    /**
     * 新建学习计划
     */
    @PostMapping
    public ResponseEntity<ApiResponse<LearningPlanDetailVO>> create(
            @Valid @RequestBody PlanCreateRequest body,
            HttpServletRequest request) {
        // @Valid 开启入参校验，不合法直接返回400
        LearningPlanDetailVO plan = planService.create(
                currentUserService.require(request).id(),
                body
        );
        // 重点：创建资源成功，返回标准HTTP 201 Created，REST规范
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(plan));
    }

    /**
     * 查询单个学习计划详情（包含计划内所有学习项）
     */
    @GetMapping("/{planId}")
    public ApiResponse<LearningPlanDetailVO> detail(
            @PathVariable Long planId,
            HttpServletRequest request) {
        // service内部会校验：这个planId是不是属于当前登录用户，防止越权查看别人计划
        return ApiResponse.success(
                planService.detail(currentUserService.require(request).id(), planId)
        );
    }

    /**
     * 修改学习计划基础信息（计划名称、描述、截止时间等，不改动里面的学习条目）
     */
    @PutMapping("/{planId}")
    public ApiResponse<LearningPlanDetailVO> update(
            @PathVariable Long planId,
            @Valid @RequestBody PlanUpdateRequest body,
            HttpServletRequest request) {
        return ApiResponse.success(
                planService.update(
                        currentUserService.require(request).id(),
                        planId,
                        body
                )
        );
    }

    /**
     * 归档学习计划（不是物理删除，软归档，保留历史记录）
     * 接口命名archive而不是delete，语义区分：归档≠删除
     */
    @DeleteMapping("/{planId}")
    public ApiResponse<Void> archive(
            @PathVariable Long planId,
            HttpServletRequest request) {
        planService.archive(currentUserService.require(request).id(), planId);
        return ApiResponse.success();
    }

    /**
     * 全量替换计划下所有学习条目（覆盖式更新）
     * 例如前端一次性重新排序、批量增删资源，直接传全新条目列表
     */
    @PutMapping("/{planId}/items")
    public ApiResponse<LearningPlanDetailVO> replaceItems(
            @PathVariable Long planId,
            @Valid @RequestBody PlanItemsReplaceRequest body,
            HttpServletRequest request) {
        return ApiResponse.success(
                planService.replaceItems(
                        currentUserService.require(request).id(),
                        planId,
                        body
                )
        );
    }

    /**
     * 局部更新计划内单条学习项（PATCH 适合局部修改）
     * 比如修改本条资源的目标完成时间、备注、是否完成标记，不改动整个计划
     */
    @PatchMapping("/{planId}/items/{resourceId}")
    public ApiResponse<LearningPlanDetailVO> updateItem(
            @PathVariable Long planId,
            @PathVariable Long resourceId,
            @Valid @RequestBody PlanItemUpdateRequest body,
            HttpServletRequest request) {
        return ApiResponse.success(
                planService.updateItem(
                        currentUserService.require(request).id(),
                        planId,
                        resourceId,
                        body
                )
        );
    }

    /**
     * 生成鼓励文案接口，根据计划完成情况返回励志提示语
     */
    @PostMapping("/{planId}/encouragement")
    public ApiResponse<Map<String, String>> encouragement(
            @PathVariable Long planId,
            HttpServletRequest request) {
        // 返回简单map，key固定message，前端直接展示鼓励文字
        return ApiResponse.success(Map.of(
                "message",
                planService.encouragement(
                        currentUserService.require(request).id(),
                        planId
                )
        ));
    }
}
