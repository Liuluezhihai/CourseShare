package com.courseshare.assistant.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * AI对话请求DTO
 * 接收前端传入的提问内容和历史对话记录，附带参数校验规则
 */
public record AiChatRequest(
        /**
         * 用户当前提问内容
         * @NotBlank：不能为null、不能是空字符串、不能全是空格
         * @Size(max = 2000)：字符长度上限2000
         */
        @NotBlank(message = "请输入问题")
        @Size(max = 2000, message = "问题不能超过 2000 个字符")
        String message,
        /**
         * 历史对话上下文列表
         * @Size(max = 8)：最多传8条历史对话，防止上下文过长
         * @Valid：开启集合内每一个AiChatTurn对象的嵌套校验
         */
        @Size(max = 8, message = "最多携带 8 条历史消息")
        List<@Valid AiChatTurn> history
) {
}
