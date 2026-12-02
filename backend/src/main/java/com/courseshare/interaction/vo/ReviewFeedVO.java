package com.courseshare.interaction.vo;

import com.courseshare.common.api.PageResult;

import java.math.BigDecimal;

/**
 * 资源评价信息流VO
 * 用于资源详情页一次性返回评价全套数据，前端直接渲染评价模块
 */
public record ReviewFeedVO(
        // 分页评价列表（其他用户的评价）
        PageResult<ReviewVO> reviews,
        // 平均分，保留1位小数
        BigDecimal averageScore,
        // 评价总条数
        long ratingCount,
        // 当前登录用户自己在该资源下的评价；游客时为null
        ReviewVO mine
) {
}
