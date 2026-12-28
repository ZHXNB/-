package com.example.shop2.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AiDTO {

    /**
     * 注意：/api/ai/chat 返回 SSE，不走 @Valid（避免校验异常返回 JSON 与 text/event-stream 冲突），
     * 参数校验在 AiService.chat 内手动完成。
     */
    public record ChatReq(Long conversationId, Long productId, String message) {
    }

    public record FeedbackReq(
            @NotNull(message = "messageId 不能为空") Long messageId,
            @NotNull(message = "rating 不能为空") Integer rating,
            @Size(max = 255, message = "原因最多 255 字") String reason
    ) {
    }

    public record KnowledgeReq(
            @NotBlank(message = "类型不能为空") @Size(max = 30) String type,
            @NotBlank(message = "标题不能为空") @Size(max = 120) String title,
            @NotBlank(message = "内容不能为空") String content,
            @Size(max = 255) String keywords,
            Integer enabled,
            Integer sort
    ) {
    }
}
