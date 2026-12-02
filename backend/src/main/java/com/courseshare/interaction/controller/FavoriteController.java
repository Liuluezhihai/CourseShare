package com.courseshare.interaction.controller;

import com.courseshare.auth.annotation.RequireAuth;
import com.courseshare.auth.service.CurrentUserService;
import com.courseshare.common.api.ApiResponse;
import com.courseshare.common.api.PageResult;
import com.courseshare.common.util.PageQuery;
import com.courseshare.interaction.service.FavoriteService;
import com.courseshare.resource.vo.ResourceListItemVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 收藏模块控制器
 * 登录用户资源收藏、取消收藏、查询我的收藏列表、查询已收藏ID集合
 */
@RestController
// 接口统一前缀 /api
@RequestMapping("/api")
public class FavoriteController {

    // 收藏业务服务（父容器Bean）
    private final FavoriteService favoriteService;
    // 获取当前登录用户工具服务（父容器Bean）
    private final CurrentUserService currentUserService;

    /**
     * 构造注入依赖
     * @param favoriteService 收藏业务层
     * @param currentUserService 当前登录用户获取服务
     */
    public FavoriteController(FavoriteService favoriteService, CurrentUserService currentUserService) {
        this.favoriteService = favoriteService;
        this.currentUserService = currentUserService;
    }

    /**
     * 收藏资源
     * @RequireAuth：需要登录，由AuthInterceptor或者AOP切面校验登录状态
     * @param id 资源id
     * @param request Http请求对象，用于从请求中取出当前登录用户信息
     * @return 统一成功响应，无返回数据
     */
    @RequireAuth
    @PutMapping("/resources/{id}/favorite")
    public ApiResponse<Void> favorite(@PathVariable Long id, HttpServletRequest request) {
        // require()：获取当前用户，未登录直接抛异常
        favoriteService.favorite(id, currentUserService.require(request).id());
        return ApiResponse.success();
    }

    /**
     * 取消收藏资源
     * @RequireAuth：需要登录
     * @param id 资源id
     * @param request Http请求对象
     * @return 统一成功响应，无返回数据
     */
    @RequireAuth
    @DeleteMapping("/resources/{id}/favorite")
    public ApiResponse<Void> unfavorite(@PathVariable Long id, HttpServletRequest request) {
        favoriteService.unfavorite(id, currentUserService.require(request).id());
        return ApiResponse.success();
    }

    /**
     * 分页查询【我】的收藏列表
     * 注意：这里没有写@RequireAuth，但是内部调用了currentUserService.require()，依然会校验登录
     * @param query 分页参数（pageNum、pageSize），@ModelAttribute绑定url参数
     * @param request Http请求对象
     * @return 分页结果，元素为前端展示用资源VO
     */
    @GetMapping("/me/favorites")
    public ApiResponse<PageResult<ResourceListItemVO>> page(
            @ModelAttribute PageQuery query,
            HttpServletRequest request) {
        return ApiResponse.success(favoriteService.page(currentUserService.require(request).id(), query));
    }

    /**
     * 获取当前用户全部收藏的资源ID列表
     * 场景：前端进入资源列表时，一次性拿到所有已收藏id，用来批量标记收藏状态，避免循环查库
     * @param request Http请求对象
     * @return 资源id集合
     */
    @GetMapping("/me/favorite-ids")
    public ApiResponse<List<Long>> ids(HttpServletRequest request) {
        return ApiResponse.success(favoriteService.resourceIds(currentUserService.require(request).id()));
    }
}
