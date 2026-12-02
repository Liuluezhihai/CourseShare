package com.courseshare.recommendation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseshare.common.util.PageQuery;
import com.courseshare.recommendation.client.QdrantClient;
import com.courseshare.recommendation.mapper.RecommendationMapper;
import com.courseshare.recommendation.vo.RecommendationCandidateVO;
import com.courseshare.recommendation.vo.ResourceInterestVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

    @Mock
    private RecommendationMapper recommendationMapper;
    @Mock
    private QdrantClient qdrantClient;
    private RecommendationService recommendationService;

    @BeforeEach
    void setUp() {
        recommendationService = new RecommendationService(recommendationMapper, qdrantClient, 60);
    }

    @Test
    void guestGetsDeterministicFallback() {
        Page<RecommendationCandidateVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(candidate(7L, 1L)));
        when(recommendationMapper.selectFallbackPage(any(), eq(null))).thenReturn(page);

        var result = recommendationService.feed(null, new PageQuery());

        assertEquals("guest", result.mode());
        assertFalse(result.personalized());
        assertEquals(1, result.resources().records().size());
    }

    @Test
    void qdrantFailureFallsBackForLoggedInUser() {
        when(qdrantClient.configured()).thenReturn(true);
        ResourceInterestVO interest = new ResourceInterestVO();
        interest.setResourceId(1L);
        interest.setTitle("Spring");
        interest.setCategoryId(1L);
        interest.setWeight(3L);
        interest.setLastActivityAt(LocalDateTime.now());
        when(recommendationMapper.selectRecentInterests(9L, 20)).thenReturn(List.of(interest));
        when(qdrantClient.vectors(any())).thenThrow(new IllegalStateException("qdrant down"));
        Page<RecommendationCandidateVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(candidate(7L, 1L)));
        when(recommendationMapper.selectFallbackPage(any(), eq(9L))).thenReturn(page);

        var result = recommendationService.feed(9L, new PageQuery());

        assertEquals("fallback", result.mode());
        assertEquals(true, result.personalized());
    }

    private RecommendationCandidateVO candidate(Long id, Long categoryId) {
        RecommendationCandidateVO candidate = new RecommendationCandidateVO();
        candidate.setId(id);
        candidate.setCategoryId(categoryId);
        candidate.setTitle("资源");
        candidate.setSummary("摘要");
        candidate.setPopularScore(10L);
        candidate.setAverageRating(new BigDecimal("4.0"));
        candidate.setRatingCount(2L);
        candidate.setFavoriteCount(1L);
        candidate.setReviewLikeCount(0L);
        candidate.setViewCount(5L);
        candidate.setDownloadCount(1L);
        candidate.setPublishedAt(LocalDateTime.now().minusDays(2));
        candidate.setCreatedAt(LocalDateTime.now().minusDays(2));
        candidate.setUpdatedAt(LocalDateTime.now());
        candidate.setVersion(0);
        return candidate;
    }
}
