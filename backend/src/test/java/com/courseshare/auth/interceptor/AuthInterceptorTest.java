package com.courseshare.auth.interceptor;

import com.courseshare.auth.service.CurrentUserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AuthInterceptorTest {

    @Mock
    private CurrentUserService currentUserService;
    @InjectMocks
    private AuthInterceptor authInterceptor;

    @Test
    void privateMeApiRequiresLogin() {
        MockHttpServletRequest request = request("/course-share", "/course-share/api/me/learning/summary");

        assertTrue(authInterceptor.preHandle(
                request,
                new MockHttpServletResponse(),
                new Object()
        ));

        verify(currentUserService).require(request);
        verify(currentUserService, never()).loadOptional(request);
    }

    @Test
    void publicApiOnlyLoadsOptionalUser() {
        MockHttpServletRequest request = request("/course-share", "/course-share/api/resources");

        assertTrue(authInterceptor.preHandle(
                request,
                new MockHttpServletResponse(),
                new Object()
        ));

        verify(currentUserService).loadOptional(request);
        verify(currentUserService, never()).require(request);
    }

    private MockHttpServletRequest request(String contextPath, String requestUri) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", requestUri);
        request.setContextPath(contextPath);
        return request;
    }
}
