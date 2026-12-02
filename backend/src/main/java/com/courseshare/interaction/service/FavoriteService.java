package com.courseshare.interaction.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseshare.common.api.PageResult;
import com.courseshare.common.exception.BusinessException;
import com.courseshare.common.exception.ErrorCode;
import com.courseshare.common.util.PageQuery;
import com.courseshare.interaction.mapper.ResourceFavoriteMapper;
import com.courseshare.learning.service.LearningActivityService;
import com.courseshare.resource.mapper.CmsArticleMapper;
import com.courseshare.resource.vo.ResourceListItemVO;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 收藏业务服务
 * 处理资源收藏、取消收藏、查询收藏ID、分页我的收藏列表
 */
@Service
public class FavoriteService {

    private final ResourceFavoriteMapper favoriteMapper;
    private final CmsArticleMapper articleMapper;
    private final LearningActivityService activityService;

    public FavoriteService(
            ResourceFavoriteMapper favoriteMapper,
            CmsArticleMapper articleMapper,
            LearningActivityService activityService) {
        this.favoriteMapper = favoriteMapper;
        this.articleMapper = articleMapper;
        this.activityService = activityService;
    }

    /**
     * 收藏资源
     * @param resourceId 资源ID
     * @param userId 当前用户ID
     */
    public void favorite(Long resourceId, Long userId) {
        // 校验：资源必须存在且是已发布公开资源，不能收藏草稿、已删除资源
        requirePublicResource(resourceId);
        // insertIgnore：新增收藏，已存在则返回0；大于0代表本次是新增成功
        if (favoriteMapper.insertIgnore(userId, resourceId) > 0) {
            // 新增收藏成功才记录学习行为日志，重复收藏不重复埋点
            activityService.record(userId, resourceId, LearningActivityService.FAVORITE);
        }
    }

    /**
     * 取消收藏资源
     * @param resourceId 资源ID
     * @param userId 当前用户ID
     */
    public void unfavorite(Long resourceId, Long userId) {
        favoriteMapper.delete(userId, resourceId);
    }

    /**
     * 获取用户全部收藏资源ID列表
     * 用于前端列表页批量标记已收藏状态
     * @param userId 用户ID
     * @return 收藏资源id集合
     */
    public List<Long> resourceIds(Long userId) {
        return favoriteMapper.selectResourceIds(userId);
    }

    /**
     * 分页查询我的收藏资源列表
     * @param userId 用户ID
     * @param query 分页参数
     * @return 统一分页包装结果
     */
    public PageResult<ResourceListItemVO> page(Long userId, PageQuery query) {
        Page<ResourceListItemVO> page = new Page<>(query.normalizedPage(), query.normalizedSize());
        return PageResult.from(favoriteMapper.selectFavoritePage(page, userId));
    }

    /**
     * 私有校验方法：资源必须存在并且是公开可访问的
     * @param resourceId 资源ID
     */
    private void requirePublicResource(Long resourceId) {
        // 第二个参数true：只查询已发布的资源
        if (articleMapper.selectResourceDetail(resourceId, true) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "资源不存在或尚未发布");
        }
    }
}
