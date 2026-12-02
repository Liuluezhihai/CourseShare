package com.courseshare.interaction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseshare.interaction.entity.ResourceReview;
import com.courseshare.interaction.vo.MyReviewVO;
import com.courseshare.interaction.vo.ReviewStatsVO;
import com.courseshare.interaction.vo.ReviewVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * 评价Mapper
 * 继承BaseMapper，自带MyBatis-Plus基础CRUD；额外自定义复杂查询、统计、局部更新SQL
 */
public interface ResourceReviewMapper extends BaseMapper<ResourceReview> {

    /**
     * 根据资源id+用户id查询单条评价
     * 业务：一个用户对同一个资源只能有一条评价
     * @param resourceId 资源id
     * @param userId 用户id
     * @return 评价实体
     */
    ResourceReview selectByResourceAndUser(
            @Param("resourceId") Long resourceId,
            @Param("userId") Long userId
    );

    /**
     * 分页查询公开评价列表（资源详情页评价信息流）
     * @param page MP分页对象
     * @param resourceId 资源id
     * @param viewerId 浏览者用户id（null=游客，用来标记当前用户是否点赞）
     * @param includeHidden 是否查询被隐藏评价（管理员true，普通用户false）
     * @return 评价VO分页，直接返回给上层组装ReviewFeedVO
     */
    IPage<ReviewVO> selectPublicPage(
            Page<ReviewVO> page,
            @Param("resourceId") Long resourceId,
            @Param("viewerId") Long viewerId,
            @Param("includeHidden") boolean includeHidden
    );

    /**
     * 查询当前用户在该资源下自己的评价
     * @param resourceId 资源id
     * @param userId 用户id
     * @return 评价VO
     */
    ReviewVO selectMine(
            @Param("resourceId") Long resourceId,
            @Param("userId") Long userId
    );

    /**
     * 查询评价统计信息：总评价数、平均分、各星级数量
     * @param resourceId 资源id
     * @return 统计VO
     */
    ReviewStatsVO selectStats(@Param("resourceId") Long resourceId);

    /**
     * 分页查询【我发布的所有评价】
     * @param page MP分页对象
     * @param userId 当前用户id
     * @return 我的评价VO分页
     */
    IPage<MyReviewVO> selectMyPage(Page<MyReviewVO> page, @Param("userId") Long userId);

    /**
     * 局部更新评价内容、评分（只改这几个字段，不更新全表）
     * @param id 评价id
     * @param score 新评分
     * @param content 新评价文字
     * @param now 当前时间，用于更新updateTime
     * @return 影响行数
     */
    int updateContent(
            @Param("id") Long id,
            @Param("score") Integer score,
            @Param("content") String content,
            @Param("now") LocalDateTime now
    );

    /**
     * 管理员修改评价可见状态（修改status）
     * @param id 评价id
     * @param status 状态码（0隐藏/1正常展示）
     * @return 影响行数
     */
    int updateVisibility(@Param("id") Long id, @Param("status") Integer status);

    /**
     * 点赞：点赞计数+1
     * @param id 评价id
     * @return 影响行数
     */
    int incrementLikeCount(@Param("id") Long id);

    /**
     * 取消点赞：点赞计数-1
     * @param id 评价id
     * @return 影响行数
     */
    int decrementLikeCount(@Param("id") Long id);

    /**
     * 删除用户在该资源下的评价
     * @param resourceId 资源id
     * @param userId 用户id
     * @return 影响行数
     */
    int deleteByResourceAndUser(@Param("resourceId") Long resourceId, @Param("userId") Long userId);
}
