package com.courseshare.assistant.service;

import com.courseshare.assistant.client.AiChatClient;
import com.courseshare.assistant.dto.AiChatRequest;
import com.courseshare.common.exception.BusinessException;
import com.courseshare.common.exception.ErrorCode;
import com.courseshare.resource.mapper.CmsArticleMapper;
import com.courseshare.resource.vo.ResourceDetailVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiChatServiceTest {

    @Mock
    private CmsArticleMapper articleMapper;
    @Mock
    private AiChatClient chatClient;
    @Mock
    private AiChatRateLimiter rateLimiter;
    @InjectMocks
    private AiChatService chatService;

    @Test
    @SuppressWarnings("unchecked")
    void sendsArticleContextAndReturnsAnswer() {
        when(rateLimiter.allow(9L)).thenReturn(true);
        when(chatClient.configured()).thenReturn(true);
        ResourceDetailVO article = new ResourceDetailVO();
        article.setId(7L);
        article.setTitle("Spring MVC");
        article.setSummary("请求链路");
        article.setContent("# 正文\nDispatcherServlet 负责请求分发。");
        when(articleMapper.selectResourceDetail(7L, true)).thenReturn(article);
        when(chatClient.chat(any())).thenReturn("## 回答\n请求先进入 DispatcherServlet。");

        var response = chatService.chat(
                9L,
                7L,
                new AiChatRequest("这篇文章讲了什么？", List.of())
        );

        ArgumentCaptor<List<AiChatClient.ChatMessage>> captor =
                ArgumentCaptor.forClass(List.class);
        verify(chatClient).chat(captor.capture());
        assertEquals("system", captor.getValue().get(0).role());
        assertTrue(captor.getValue().get(0).content().contains("DispatcherServlet"));
        assertTrue(response.answer().contains("DispatcherServlet"));
        assertEquals(3, response.suggestedPrompts().size());
    }

    @Test
    void rateLimitStopsRequestBeforeCallingModel() {
        when(rateLimiter.allow(9L)).thenReturn(false);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> chatService.chat(9L, 7L, new AiChatRequest("问题", List.of()))
        );

        assertEquals(ErrorCode.TOO_MANY_REQUESTS, exception.getErrorCode());
        verify(articleMapper, never()).selectResourceDetail(any(), any(Boolean.class));
    }
}
