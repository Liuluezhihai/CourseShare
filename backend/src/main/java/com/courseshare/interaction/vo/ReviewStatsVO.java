package com.courseshare.interaction.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 评价统计VO
 * 存放资源评价的统计指标，供评价信息流聚合使用
 */
@Data
public class ReviewStatsVO {
    // 评价平均分，BigDecimal保证小数精度，例如 4.2
    private BigDecimal averageScore;
    // 评价总条数
    private Long ratingCount;
}
