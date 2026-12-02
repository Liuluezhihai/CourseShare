package com.courseshare.interaction.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseshare.common.api.PageResult;
import com.courseshare.common.exception.BusinessException;
import com.courseshare.common.exception.ErrorCode;
import com.courseshare.common.util.PageQuery;
import com.courseshare.interaction.dto.ReviewSaveRequest;
import com.courseshare.interaction.entity.ResourceReview;
import com.courseshare.interaction.mapper.ResourceReviewMapper;
import com.courseshare.interaction.mapper.ReviewLikeMapper;
import com.courseshare.interaction.vo.MyReviewVO;
import com.courseshare.interaction.vo.ReviewFeedVO;
import com.courseshare.interaction.vo.ReviewStatsVO;
import com.courseshare.interaction.vo.ReviewVO;
import com.courseshare.resource.mapper.CmsArticleMapper;
import com.courseshare.resource.vo.ResourceDetailVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 评价业务服务
 * 负责评价信息流查询、新增/编辑评价、删除评价、点赞/取消点赞、管理员修改可见状态、查询我的评价
 */
@Service
public class ReviewService {

    private final ResourceReviewMapper reviewMapper;
    private final ReviewLikeMapper likeMapper;
    private final CmsArticleMapper articleMapper;

    public ReviewService(
            ResourceReviewMapper reviewMapper,
            ReviewLikeMapper likeMapper,
            CmsArticleMapper articleMapper) {
        this.reviewMapper = reviewMapper;
        this.likeMapper = likeMapper;
        this.articleMapper = articleMapper;
    }

    /**
     * 获取资源评价信息流（给资源详情页）
     * @param resourceId 资源id
     * @param viewerId 浏览用户id，null代表游客
     * @param includeHidden 是否查询隐藏评价（管理员true）
     * @param query 分页参数
     * @return 评价信息流VO，包含分页评价列表、平均分、评价总数、当前用户自己的评价
     */
    public ReviewFeedVO feed(Long resourceId, Long viewerId, boolean includeHidden, PageQuery query) {
        // 校验资源必须公开可访问
        requirePublicResource(resourceId);
        Page<ReviewVO> page = new Page<>(query.normalizedPage(), query.normalizedSize());
        PageResult<ReviewVO> reviews = PageResult.from(
                reviewMapper.selectPublicPage(page, resourceId, viewerId, includeHidden)
        );
        // 查询评价统计数据：平均分、评价条数
        ReviewStatsVO stats = reviewMapper.selectStats(resourceId);
        BigDecimal average = stats == null || stats.getAverageScore() == null
                ? BigDecimal.ZERO.setScale(1)
                : stats.getAverageScore();
        long ratingCount = stats == null || stats.getRatingCount() == null ? 0L : stats.getRatingCount();
        // 查询当前登录用户在该资源下自己的评价（用于前端回显自己的评价）
        ReviewVO mine = viewerId == null ? null : reviewMapper.selectMine(resourceId, viewerId);
        return new ReviewFeedVO(reviews, average, ratingCount, mine);
    }

    /**
     * 新增 / 修改评价（同一个用户对同一个资源只能一条评价）
     * @Transactional：新增、更新操作加事务，保证原子性
     * @param resourceId 资源id
     * @param userId 当前用户id
     * @param request 评价提交参数（评分、内容）
     * @return 保存后的评价VO
     */
    @Transactional
    public ReviewVO save(Long resourceId, Long userId, ReviewSaveRequest request) {
        ResourceDetailVO resource = requirePublicResource(resourceId);
        // 业务规则：不能评价自己发布的资源
        if (resource.getAuthorId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "不能评价自己发布的资源");
        }
        // 内容清洗、校验
        String content = normalizeContent(request.content());
        // 查询该用户在这个资源下是否已有评价
        ResourceReview existing = reviewMapper.selectByResourceAndUser(resourceId, userId);
        if (existing == null) {
            // 新增评价，默认状态1（正常展示），点赞数初始0
            ResourceReview review = new ResourceReview();
            review.setResourceId(resourceId);
            review.setUserId(userId);
            review.setScore(request.score());
            review.setContent(content);
            review.setStatus(1);
            review.setLikeCount(0L);
            reviewMapper.insert(review);
        } else {
            // 已有评价，局部更新评分和内容，同时更新updateTime
            reviewMapper.updateContent(existing.getId(), request.score(), content, LocalDateTime.now());
        }
        // 返回最新的评价信息
        return reviewMapper.selectMine(resourceId, userId);
    }

    /**
     * 删除自己的评价
     */
    @Transactional
    public void delete(Long resourceId, Long userId) {
        reviewMapper.deleteByResourceAndUser(resourceId, userId);
    }

    /**
     * 给评价点赞
     * 两步：插入点赞关联记录 + 评价点赞计数+1，事务包裹保证一致
     */
    @Transactional
    public void like(Long reviewId, Long userId) {
        ResourceReview review = requireReview(reviewId);
        // 隐藏的评价不允许点赞
        if (Integer.valueOf(0).equals(review.getStatus())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "评价不存在或已隐藏");
        }
        // 校验评价所属资源必须是公开资源
        requirePublicResource(review.getResourceId());
        // insertIgnore 返回>0代表是本次新增点赞，才去增加计数；重复点赞不修改计数
        if (likeMapper.insertIgnore(reviewId, userId) > 0) {
            reviewMapper.incrementLikeCount(reviewId);
        }
    }

    /**
     * 取消点赞
     * 两步：删除点赞记录 + 点赞计数-1，事务包裹
     */
    @Transactional
    public void unlike(Long reviewId, Long userId) {
        if (likeMapper.delete(reviewId, userId) > 0) {
            reviewMapper.decrementLikeCount(reviewId);
        }
    }

    /**
     * 管理员接口：修改评价可见状态（显示/隐藏）
     * @param reviewId 评价id
     * @param visible true=展示(1)，false=隐藏(0)
     */
    @Transactional
    public void setVisibility(Long reviewId, boolean visible) {
        requireReview(reviewId);
        reviewMapper.updateVisibility(reviewId, visible ? 1 : 0);
    }

    /**
     * 分页查询当前用户发布过的所有评价（我的评价列表）
     */
    public PageResult<MyReviewVO> myPage(Long userId, PageQuery query) {
        Page<MyReviewVO> page = new Page<>(query.normalizedPage(), query.normalizedSize());
        return PageResult.from(reviewMapper.selectMyPage(page, userId));
    }

    /**
     * 校验评价是否存在，不存在抛异常
     */
    private ResourceReview requireReview(Long reviewId) {
        ResourceReview review = reviewMapper.selectById(reviewId);
        if (review == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "评价不存在");
        }
        return review;
    }

    /**
     * 校验资源存在并且是已发布公开资源
     */
    private ResourceDetailVO requirePublicResource(Long resourceId) {
        ResourceDetailVO resource = articleMapper.selectResourceDetail(resourceId, true);
        if (resource == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "资源不存在或尚未发布");
        }
        return resource;
    }

    /**
     * 评价内容清洗：去空格、判空、长度校验
     * 空/空白字符串统一转为null，数据库不存空串
     */
    private String normalizeContent(String content) {
        if (content == null || content.isBlank()) {
            return null;
        }
        String value = content.trim();
        if (value.length() > 500) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "短评不能超过 500 个字符");
        }
        return value;
    }
}
