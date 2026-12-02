package com.courseshare.recommendation.vo;

import com.courseshare.resource.vo.DiscoverResourceVO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 推荐结果返回VO，继承基础资源VO，携带推荐打分、排名、推荐链路信息
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RecommendedResourceVO extends DiscoverResourceVO {
    // 推荐排名
    private Integer rank;
    // 推荐综合得分
    private Double recommendationScore;
    // 推荐理由文案，展示给前端
    private String recommendationReason;
    // 是否由语义向量链路生成，true=向量推荐，false=兜底规则推荐
    private Boolean semantic;
}
