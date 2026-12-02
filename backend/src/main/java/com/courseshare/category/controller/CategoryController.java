package com.courseshare.category.controller;

import com.courseshare.category.service.CategoryService;
import com.courseshare.category.vo.CategoryTreeNode;
import com.courseshare.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 前台公开分类接口
 * 不需要登录、不需要权限，游客和登录用户都可以查看分类树
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /**
     * 获取公开分类树形结构
     * 一般只返回启用状态的分类，给前端首页、课程筛选使用
     * @return 分类树节点列表
     */
    @GetMapping("/tree")
    public ApiResponse<List<CategoryTreeNode>> tree() {
        return ApiResponse.success(categoryService.publicTree());
    }
}
