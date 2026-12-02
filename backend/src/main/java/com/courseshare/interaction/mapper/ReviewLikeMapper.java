package com.courseshare.interaction.mapper;

import org.apache.ibatis.annotations.Param;

/**
 * 评价点赞 Mapper
 * 对应评价点赞中间表，记录【用户-评价】的点赞关系，多对多
 */
public interface ReviewLikeMapper {

    /**
     * 新增点赞记录，已存在则忽略
     * 底层一般是 INSERT IGNORE，表上需要 review_id + user_id 联合唯一索引
     * @param reviewId 评价ID
     * @param userId 用户ID
     * @return 影响行数：1=点赞成功，0=已经点过赞
     */
    int insertIgnore(@Param("reviewId") Long reviewId, @Param("userId") Long userId);

    /**
     * 删除点赞记录（取消点赞）
     * @param reviewId 评价ID
     * @param userId 用户ID
     * @return 影响行数：1=取消成功，0=原本没有这条点赞记录
     */
    int delete(@Param("reviewId") Long reviewId, @Param("userId") Long userId);
}
