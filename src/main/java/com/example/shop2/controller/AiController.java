package com.example.shop2.controller;

import com.example.shop2.common.Result;
import com.example.shop2.dto.AiDTO;
import com.example.shop2.entity.AiConversation;
import com.example.shop2.entity.AiFeedback;
import com.example.shop2.entity.AiMessage;
import com.example.shop2.service.AiService;
import com.example.shop2.util.UserContext;
import jakarta.annotation.PreDestroy;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * AI 问答（需登录）
 * POST   /api/ai/chat                     SSE 流式问答：event: delta / done / error
 * GET    /api/ai/conversations            我的会话列表
 * GET    /api/ai/conversations/{id}/messages 会话消息
 * DELETE /api/ai/conversations/{id}       删除会话（连带消息）
 * POST   /api/ai/feedback                 回答反馈（1 有用 / -1 没用）
 */
@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiService aiService;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(@RequestBody AiDTO.ChatReq req) {
        Long userId = UserContext.userId();
        SseEmitter emitter = new SseEmitter(180_000L);
        executor.execute(() -> aiService.chat(userId, req, emitter));
        return emitter;
    }

    @GetMapping("/conversations")
    public Result<List<AiConversation>> conversations() {
        return Result.ok(aiService.listConversations(UserContext.userId()));
    }

    @GetMapping("/conversations/{id}/messages")
    public Result<List<AiMessage>> messages(@PathVariable Long id) {
        return Result.ok(aiService.listMessages(UserContext.userId(), id));
    }

    @DeleteMapping("/conversations/{id}")
    public Result<Void> deleteConversation(@PathVariable Long id) {
        aiService.deleteConversation(UserContext.userId(), id);
        return Result.ok();
    }

    @PostMapping("/feedback")
    public Result<AiFeedback> feedback(@Valid @RequestBody AiDTO.FeedbackReq req) {
        return Result.ok(aiService.feedback(UserContext.userId(), req));
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }
}
