package com.courseshare.assistant.dto;

import java.util.List;

/**
 * AI对话返回DTO
 * 封装AI回答内容以及推荐提示词，返回给前端
 */
public record AiChatResponse(
        /**
         * AI生成的回答文本
         */
        String answer,
        /**
         * 推荐的后续提问提示词列表，用于前端快捷提问
         */
        List<String> suggestedPrompts
) {
}
