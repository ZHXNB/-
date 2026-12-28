package com.example.shop2.controller;

import com.example.shop2.common.Result;
import com.example.shop2.entity.TryOnTask;
import com.example.shop2.service.TryOnService;
import com.example.shop2.util.UserContext;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 一键试穿（需登录）
 * POST   /api/tryon          上传人像（multipart: personImage + productId）→ 返回试穿任务与结果
 * GET    /api/tryon/{id}     查询任务
 * GET    /api/tryon/mine     我的试穿记录（可按 productId 过滤）
 * DELETE /api/tryon/{id}     删除任务（连带清理上传图与结果图）
 */
@RestController
@RequestMapping("/api/tryon")
public class TryOnController {

    private final TryOnService tryOnService;

    public TryOnController(TryOnService tryOnService) {
        this.tryOnService = tryOnService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<TryOnTask> create(@RequestParam("personImage") MultipartFile personImage,
                                    @RequestParam("productId") Long productId) {
        return Result.ok(tryOnService.create(UserContext.userId(), productId, personImage));
    }

    @GetMapping("/{id}")
    public Result<TryOnTask> get(@PathVariable Long id) {
        return Result.ok(tryOnService.get(UserContext.userId(), UserContext.isAdmin(), id));
    }

    @GetMapping("/mine")
    public Result<List<TryOnTask>> mine(@RequestParam(required = false) Long productId,
                                        @RequestParam(defaultValue = "10") int size) {
        return Result.ok(tryOnService.mine(UserContext.userId(), productId, size));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        tryOnService.delete(UserContext.userId(), UserContext.isAdmin(), id);
        return Result.ok();
    }
}
