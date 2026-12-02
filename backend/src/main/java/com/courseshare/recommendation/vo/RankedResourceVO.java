package com.courseshare.recommendation.vo;

import com.courseshare.resource.vo.DiscoverResourceVO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 排行榜资源VO，继承DiscoverResourceVO，携带周期排行指标与排行得分信息
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RankedResourceVO extends DiscoverResourceVO {
    // 排行名次
    private Integer rank;
    // 统计周期内浏览量
    private Long periodViewCount;
    // 统计周期内下载量
    private Long periodDownloadCount;
    // 统计周期内收藏量
    private Long periodFavoriteCount;
    // 统计周期内评分人数
    private Long periodRatingCount;
    // 统计周期内平均分
    private BigDecimal periodAverageRating;
    // 统计周期内评论点赞数
    private Long periodReviewLikeCount;
    // 排行榜综合得分
    private BigDecimal rankingScore;
    // 排行理由说明
    private String rankingReason;
    // 统计窗口标识，例如 day / week / month
    private String window;
}
