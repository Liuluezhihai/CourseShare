package com.courseshare.recommendation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseshare.common.util.PageQuery;
import com.courseshare.recommendation.mapper.RankingMapper;
import com.courseshare.recommendation.vo.RankedResourceVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RankingServiceTest {

    @Mock
    private RankingMapper rankingMapper;
    @InjectMocks
    private RankingService rankingService;

    @Test
    void invalidParametersFallBackAndRowsReceiveRanksAndReasons() {
        Page<RankedResourceVO> page = new Page<>(1, 10, 1);
        RankedResourceVO resource = new RankedResourceVO();
        resource.setId(7L);
        resource.setPeriodDownloadCount(12L);
        resource.setPeriodAverageRating(new BigDecimal("4.5"));
        page.setRecords(java.util.List.of(resource));
        when(rankingMapper.selectRankingPage(any(), eq("popular"), any()))
                .thenReturn(page);
        PageQuery query = new PageQuery();

        var result = rankingService.page("invalid", "invalid", query);

        assertEquals(1, result.records().get(0).getRank());
        assertEquals("30d", result.records().get(0).getWindow());
        assertEquals(true, result.records().get(0).getRankingReason().contains("综合热度"));
    }
}
