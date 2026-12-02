package com.courseshare.recommendation.controller;

import com.courseshare.common.api.ApiResponse;
import com.courseshare.common.api.PageResult;
import com.courseshare.common.util.PageQuery;
import com.courseshare.recommendation.service.RankingService;
import com.courseshare.recommendation.vo.RankedResourceVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 资源排行榜接口
 * 对外提供按不同维度、时间窗口分页查询资源榜单
 */
@RestController
@RequestMapping("/api/rankings")
public class RankingController {

    private final RankingService rankingService;

    public RankingController(RankingService rankingService) {
        this.rankingService = rankingService;
    }

    /**
     * 分页获取排行榜
     * @param dimension 排行维度，默认popular（热度），可以扩展：浏览、收藏、评分等
     * @param window 统计时间窗口，默认30d，例如7d、1d、all
     * @param query 分页参数（页码、页大小）
     */
    @GetMapping
    public ApiResponse<PageResult<RankedResourceVO>> page(
            @RequestParam(required = false, defaultValue = "popular") String dimension,
            @RequestParam(required = false, defaultValue = "30d") String window,
            @ModelAttribute PageQuery query) {
        return ApiResponse.success(rankingService.page(dimension, window, query));
    }
}
