package com.courseshare.recommendation.vo;

import com.courseshare.common.api.PageResult;

/**
 * 推荐信息流返回VO
 * 封装推荐结果分页数据、推荐模式标识、是否个性化、前端提示文案
 */
public record RecommendationFeedVO(
        PageResult<RecommendedResourceVO> resources,  // 分页推荐资源列表
        String mode,                                 // 推荐模式：semantic / fallback / guest
        boolean personalized,                       // 是否为个性化推荐
        String message                               // 前端展示提示信息
) {
}
