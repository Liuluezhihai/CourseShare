package com.courseshare.learning.service;

import com.courseshare.common.exception.BusinessException;
import com.courseshare.common.exception.ErrorCode;
import com.courseshare.learning.dto.PlanItemUpdateRequest;
import com.courseshare.learning.entity.LearningPlan;
import com.courseshare.learning.entity.LearningPlanItem;
import com.courseshare.learning.mapper.LearningPlanItemMapper;
import com.courseshare.learning.mapper.LearningPlanMapper;
import com.courseshare.learning.mapper.UserResourceLearningMapper;
import com.courseshare.learning.vo.LearningPlanDetailVO;
import com.courseshare.resource.mapper.CmsArticleMapper;
import com.courseshare.resource.vo.ResourceDetailVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LearningPlanServiceTest {

    @Mock
    private LearningPlanMapper planMapper;
    @Mock
    private LearningPlanItemMapper itemMapper;
    @Mock
    private UserResourceLearningMapper learningMapper;
    @Mock
    private CmsArticleMapper articleMapper;
    @Mock
    private LearningActivityService activityService;

    private LearningPlanService planService;

    @BeforeEach
    void setUp() {
        planService = new LearningPlanService(
                planMapper,
                itemMapper,
                learningMapper,
                articleMapper,
                activityService
        );
    }

    @Test
    void completingPlanItemUpdatesLearningStatusAndRecomputesPlan() {
        LearningPlan plan = plan(5L, 9L, LearningPlanService.ACTIVE, 3);
        LearningPlanItem item = item(5L, 7L);
        when(planMapper.selectById(5L)).thenReturn(plan);
        when(itemMapper.selectOne(any())).thenReturn(item);
        when(articleMapper.selectResourceDetail(7L, true)).thenReturn(new ResourceDetailVO());
        when(itemMapper.updateById(item)).thenReturn(1);
        when(planMapper.selectActivePlanIdsContainingResource(9L, 7L)).thenReturn(List.of(5L));
        when(planMapper.selectPlanDetail(9L, 5L)).thenReturn(new LearningPlanDetailVO());
        when(planMapper.selectPlanItems(5L)).thenReturn(List.of());

        planService.updateItem(
                9L,
                5L,
                7L,
                new PlanItemUpdateRequest(true, 3)
        );

        assertEquals(1, item.getCompleted());
        verify(learningMapper).upsertPlanItemStatus(
                eq(9L),
                eq(7L),
                eq(LearningService.COMPLETED),
                any()
        );
        verify(itemMapper).update(isNull(), any());
        verify(planMapper, atLeastOnce()).recomputePlanStatus(9L, 5L);
    }

    @Test
    void offlineResourceCannotBeMarkedCompleteAgain() {
        when(planMapper.selectById(5L))
                .thenReturn(plan(5L, 9L, LearningPlanService.ACTIVE, 3));
        when(itemMapper.selectOne(any())).thenReturn(item(5L, 7L));
        when(articleMapper.selectResourceDetail(7L, true)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> planService.updateItem(
                        9L,
                        5L,
                        7L,
                        new PlanItemUpdateRequest(true, 3)
                )
        );

        assertEquals(ErrorCode.STATE_CONFLICT, exception.getErrorCode());
        verify(itemMapper, never()).updateById(any(LearningPlanItem.class));
    }

    private LearningPlan plan(Long id, Long userId, int status, int version) {
        LearningPlan plan = new LearningPlan();
        plan.setId(id);
        plan.setUserId(userId);
        plan.setStatus(status);
        plan.setVersion(version);
        return plan;
    }

    private LearningPlanItem item(Long planId, Long resourceId) {
        LearningPlanItem item = new LearningPlanItem();
        item.setId(11L);
        item.setPlanId(planId);
        item.setResourceId(resourceId);
        item.setCompleted(0);
        return item;
    }
}
