package com.courseshare.category.controller;

import com.courseshare.auth.annotation.RequirePermission;
import com.courseshare.category.dto.CategorySaveRequest;
import com.courseshare.category.dto.CategoryStatusRequest;
import com.courseshare.category.entity.CmsCategory;
import com.courseshare.category.service.CategoryService;
import com.courseshare.category.vo.CategoryTreeNode;
import com.courseshare.common.api.ApiResponse;
import com.courseshare.log.annotation.OperationLog;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台分类管理接口
 * 管理员对课程分类进行树查询、新增、编辑、状态切换、删除操作
 */
@RestController
@RequestMapping("/api/admin/categories")
public class AdminCategoryController {

    /**
     * 分类业务服务
     */
    private final CategoryService categoryService;

    /**
     * 构造器注入
     * @param categoryService 分类服务
     */
    public AdminCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /**
     * 查询分类树形结构
     * @return 树形节点列表
     */
    @RequirePermission("category:manage")
    @GetMapping("/tree")
    public ApiResponse<List<CategoryTreeNode>> tree() {
        return ApiResponse.success(categoryService.adminTree());
    }

    /**
     * 新增分类
     * @param request 新增分类参数DTO
     * @return 创建成功的分类实体
     */
    @RequirePermission("category:manage")
    @OperationLog(module = "分类", action = "新增")
    @PostMapping
    public ResponseEntity<ApiResponse<CmsCategory>> create(@Valid @RequestBody CategorySaveRequest request) {
        // 返回201 Created状态码，代表资源创建成功
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(categoryService.create(request)));
    }

    /**
     * 修改分类
     * @param id 分类主键
     * @param request 编辑分类参数DTO
     * @return 更新后的分类实体
     */
    @RequirePermission("category:manage")
    @OperationLog(module = "分类", action = "编辑")
    @PutMapping("/{id}")
    public ApiResponse<CmsCategory> update(
            @PathVariable Long id,
            @Valid @RequestBody CategorySaveRequest request) {
        return ApiResponse.success(categoryService.update(id, request));
    }

    /**
     * 切换分类启用/禁用状态（局部更新，只改status）
     * @param id 分类主键
     * @param request 状态参数（包含status、version用于乐观锁）
     * @return 空成功响应
     */
    @RequirePermission("category:manage")
    @OperationLog(module = "分类", action = "切换状态")
    @PatchMapping("/{id}/status")
    public ApiResponse<Void> status(
            @PathVariable Long id,
            @Valid @RequestBody CategoryStatusRequest request) {
        categoryService.changeStatus(id, request.status(), request.version());
        return ApiResponse.success();
    }

    /**
     * 删除分类
     * @param id 分类主键
     * @return 204 NoContent，无返回体
     */
    @RequirePermission("category:manage")
    @OperationLog(module = "分类", action = "删除")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
