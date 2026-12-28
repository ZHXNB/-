package com.example.shop2.controller;

import com.example.shop2.common.Result;
import com.example.shop2.dto.AiDTO;
import com.example.shop2.entity.AiKnowledge;
import com.example.shop2.service.AiService;
import com.example.shop2.util.UserContext;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * AI 问答管理端（仅管理员，/api/admin/** 由拦截器统一校验角色）
 */
@RestController
@RequestMapping("/api/admin/ai")
public class AdminAiController {

    private final AiService aiService;

    public AdminAiController(AiService aiService) {
        this.aiService = aiService;
    }

    @GetMapping("/knowledge")
    public Result<List<AiKnowledge>> listKnowledge() {
        return Result.ok(aiService.listKnowledge());
    }

    @PostMapping("/knowledge")
    public Result<AiKnowledge> createKnowledge(@Valid @RequestBody AiDTO.KnowledgeReq req) {
        return Result.ok(aiService.createKnowledge(UserContext.userId(), req));
    }

    @PutMapping("/knowledge/{id}")
    public Result<AiKnowledge> updateKnowledge(@PathVariable Long id, @Valid @RequestBody AiDTO.KnowledgeReq req) {
        return Result.ok(aiService.updateKnowledge(UserContext.userId(), id, req));
    }

    @DeleteMapping("/knowledge/{id}")
    public Result<Void> deleteKnowledge(@PathVariable Long id) {
        aiService.deleteKnowledge(id);
        return Result.ok();
    }

    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        return Result.ok(aiService.stats());
    }
}
