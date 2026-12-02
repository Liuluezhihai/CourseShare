package com.courseshare.log.controller;

import com.courseshare.auth.annotation.RequirePermission;
import com.courseshare.common.api.ApiResponse;
import com.courseshare.common.api.PageResult;
import com.courseshare.log.dto.LogQuery;
import com.courseshare.log.entity.OperationLog;
import com.courseshare.log.service.OperationLogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员操作日志查询接口
 * 只给后台管理员查看审计日志，普通用户无权访问
 */
@RestController
@RequestMapping("/api/admin/logs")
public class AdminLogController {

    // 操作日志服务
    private final OperationLogService operationLogService;

    // 构造注入
    public AdminLogController(OperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    /**
     * 分页查询操作审计日志
     * @param query 分页+筛选条件（模块、操作人、时间范围、关键词等）
     * @return 分页日志列表
     */
    // 权限注解：必须拥有 log:view 权限才能访问这个接口
    @RequirePermission("log:view")
    @GetMapping
    public ApiResponse<PageResult<OperationLog>> page(@ModelAttribute LogQuery query) {
        // 调用service分页查询，包装统一成功返回体
        return ApiResponse.success(operationLogService.page(query));
    }
}
