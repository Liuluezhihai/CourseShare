package com.courseshare.interaction.controller;

import com.courseshare.common.api.ApiResponse;
import com.courseshare.common.api.PageResult;
import com.courseshare.common.util.PageQuery;
import com.courseshare.interaction.service.DiscoverService;
import com.courseshare.resource.vo.DiscoverResourceVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 发现页资源接口 Controller
 * 面向普通用户，用于首页/发现页分页查询资源列表，支持排序
 */
@RestController
// 接口统一前缀：/api/discover，公开发现模块接口
@RequestMapping("/api/discover")
public class DiscoverController {

    // 发现页业务服务，来自父容器
    private final DiscoverService discoverService;

    /**
     * 构造注入发现页业务服务
     * @param discoverService 发现模块业务层
     */
    public DiscoverController(DiscoverService discoverService) {
        this.discoverService = discoverService;
    }

    /**
     * 分页查询发现页资源
     * @param sort 排序类型，不传默认popular（热门），例如 popular / latest
     * @param query 分页查询条件（pageNum、pageSize等，@ModelAttribute 绑定url参数）
     * @return 统一响应体，内部封装分页结果，泛型是返回给前端的DiscoverResourceVO
     */
    @GetMapping("/resources")
    public ApiResponse<PageResult<DiscoverResourceVO>> page(
            @RequestParam(required = false, defaultValue = "popular") String sort,
            @ModelAttribute PageQuery query) {
        return ApiResponse.success(discoverService.page(sort, query));
    }
}
