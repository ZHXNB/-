package com.example.shop2.controller;

import com.example.shop2.common.Result;
import com.example.shop2.dto.ReviewDTO;
import com.example.shop2.service.ReviewService;
import com.example.shop2.util.UserContext;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 商品评价接口：
 * - GET  /api/products/{productId}/reviews  公开（商品评价分页 + 评分汇总）
 * - GET  /api/reviews/mine?productId=       登录（我的评价，没有则 data=null）
 * - POST /api/reviews                       登录（新增或修改我的评价）
 * - DELETE /api/reviews/{id}                登录（删除我的评价；管理员可删任意）
 */
@RestController
@RequestMapping("/api")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/products/{productId}/reviews")
    public Result<Map<String, Object>> list(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(reviewService.listByProduct(productId, page, size));
    }

    @GetMapping("/reviews/mine")
    public Result<Map<String, Object>> mine(@RequestParam Long productId) {
        return Result.ok(reviewService.mine(UserContext.userId(), productId));
    }

    @PostMapping("/reviews")
    public Result<Map<String, Object>> save(@Valid @RequestBody ReviewDTO.ReviewReq req) {
        return Result.ok(reviewService.save(UserContext.userId(), req.productId(), req.rating(), req.content()));
    }

    @DeleteMapping("/reviews/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        reviewService.delete(UserContext.userId(), UserContext.isAdmin(), id);
        return Result.ok();
    }
}
