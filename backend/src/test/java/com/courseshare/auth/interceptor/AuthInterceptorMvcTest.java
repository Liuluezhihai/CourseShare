package com.courseshare.auth.interceptor;

import com.courseshare.auth.service.CurrentUserService;
import com.courseshare.common.exception.BusinessException;
import com.courseshare.common.exception.ErrorCode;
import com.courseshare.common.exception.GlobalExceptionHandler;
import com.courseshare.learning.controller.LearningController;
import com.courseshare.learning.service.LearningService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthInterceptorMvcTest {

    @Mock
    private CurrentUserService currentUserService;
    @Mock
    private LearningService learningService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AuthInterceptor interceptor = new AuthInterceptor(currentUserService);
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new LearningController(learningService, currentUserService)
                )
                .addInterceptors(interceptor)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void unauthenticatedMeApiReturnsUnauthorizedBeforeController() throws Exception {
        when(currentUserService.require(any()))
                .thenThrow(new BusinessException(ErrorCode.UNAUTHORIZED));

        mockMvc.perform(get("/api/me/learning/summary"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }
}
