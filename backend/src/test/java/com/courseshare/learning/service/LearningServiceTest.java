package com.courseshare.learning.service;

import com.courseshare.common.exception.BusinessException;
import com.courseshare.common.exception.ErrorCode;
import com.courseshare.learning.dto.HeartbeatRequest;
import com.courseshare.learning.dto.LearningUpdateRequest;
import com.courseshare.learning.entity.UserResourceLearning;
import com.courseshare.learning.mapper.UserResourceLearningMapper;
import com.courseshare.learning.vo.LearningResourceVO;
import com.courseshare.resource.mapper.CmsArticleMapper;
import com.courseshare.resource.vo.ResourceDetailVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LearningServiceTest {

    @Mock
    private UserResourceLearningMapper learningMapper;
    @Mock
    private CmsArticleMapper articleMapper;
    @Mock
    private LearningActivityService activityService;
    @Mock
    private LearningPlanService planService;

    private LearningService learningService;

    @BeforeEach
    void setUp() {
        learningService = new LearningService(
                learningMapper,
                articleMapper,
                activityService,
                planService
        );
    }

    @Test
    void heartbeatAddsOnlyTheSubmittedSeconds() {
        when(articleMapper.selectResourceDetail(7L, true)).thenReturn(new ResourceDetailVO());
        LearningResourceVO result = learning(2, 30);
        when(learningMapper.selectLearningResource(9L, 7L)).thenReturn(result);

        LearningResourceVO updated = learningService.heartbeat(9L, 7L, new HeartbeatRequest(30));

        assertEquals(30L, updated.getLearningSeconds());
        verify(learningMapper).upsertHeartbeat(9L, 7L, 30);
        verify(activityService).record(9L, 7L, LearningActivityService.VIEW);
    }

    @Test
    void heartbeatRejectsValuesAboveServerCap() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> learningService.heartbeat(9L, 7L, new HeartbeatRequest(61))
        );

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
        verify(learningMapper, never()).upsertHeartbeat(any(), any(), any(Long.class));
    }

    @Test
    void manualCompletionSynchronizesActivePlans() {
        UserResourceLearning entity = learningEntity(2, 120, 4);
        when(learningMapper.selectOne(any())).thenReturn(entity);
        LearningResourceVO available = learning(2, 120);
        available.setResourceAvailable(true);
        LearningResourceVO completed = learning(3, 120);
        completed.setResourceAvailable(true);
        when(learningMapper.selectLearningResource(9L, 7L)).thenReturn(available, completed);
        when(learningMapper.updateById(any(UserResourceLearning.class))).thenReturn(1);

        LearningResourceVO result = learningService.update(
                9L,
                7L,
                new LearningUpdateRequest(3, null, "重点复习请求链路", 4)
        );

        assertEquals(3, result.getLearningStatus());
        assertNotNull(entity.getCompletedAt());
        verify(activityService).record(9L, 7L, LearningActivityService.COMPLETE);
        verify(planService).syncLearningCompletion(9L, 7L, true);
    }

    @Test
    void offlineResourceCannotIncreaseStudyTimeOrBecomeCompleted() {
        UserResourceLearning entity = learningEntity(2, 120, 2);
        when(learningMapper.selectOne(any())).thenReturn(entity);
        LearningResourceVO offline = learning(2, 120);
        offline.setResourceAvailable(false);
        when(learningMapper.selectLearningResource(9L, 7L)).thenReturn(offline);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> learningService.update(
                        9L,
                        7L,
                        new LearningUpdateRequest(3, 180L, null, 2)
                )
        );

        assertEquals(ErrorCode.STATE_CONFLICT, exception.getErrorCode());
        verify(learningMapper, never()).updateById(any(UserResourceLearning.class));
    }

    private UserResourceLearning learningEntity(int status, long seconds, int version) {
        UserResourceLearning learning = new UserResourceLearning();
        learning.setId(1L);
        learning.setUserId(9L);
        learning.setResourceId(7L);
        learning.setStatus(status);
        learning.setLearningSeconds(seconds);
        learning.setVersion(version);
        return learning;
    }

    private LearningResourceVO learning(int status, long seconds) {
        LearningResourceVO learning = new LearningResourceVO();
        learning.setId(7L);
        learning.setLearningStatus(status);
        learning.setLearningSeconds(seconds);
        learning.setLearningVersion(1);
        return learning;
    }
}
