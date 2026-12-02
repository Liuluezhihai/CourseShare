package com.courseshare.recommendation.vo;

import com.courseshare.resource.vo.DiscoverResourceVO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 推荐候选资源VO，继承DiscoverResourceVO，额外携带兴趣权重字段，用于推荐打分
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RecommendationCandidateVO extends DiscoverResourceVO {
    // 兴趣权重，标记该资源是否匹配用户兴趣分类，供兜底推荐链路打分使用
    private Long interestWeight;
}
