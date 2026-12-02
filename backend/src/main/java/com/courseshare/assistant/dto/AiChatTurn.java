package com.courseshare.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 单条历史对话记录DTO
 * 用于封装一轮对话的角色与内容，配合AiChatRequest中的历史消息列表做嵌套校验
 */
public record AiChatTurn(
        /**
         * 消息角色，只允许 user（用户）或者 assistant（AI）
         * @NotBlank：不允许为空、空白字符串
         * @Pattern：正则限制只能是 user / assistant
         */
        @NotBlank(message = "历史消息不能为空")
        @Pattern(regexp = "user|assistant", message = "历史消息角色不合法")
        String role,
        /**
         * 本轮对话的文本内容
         * @NotBlank：内容不能为空
         * @Size：内容长度最大2000字符
         */
        @NotBlank(message = "历史消息不能为空")
        @Size(max = 2000, message = "历史消息不能超过 2000 个字符")
        String content
) {
}
