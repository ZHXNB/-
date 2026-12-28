package com.example.shop2.controller;

import com.example.shop2.common.PageResult;
import com.example.shop2.common.Result;
import com.example.shop2.dto.ShopDTO;
import com.example.shop2.entity.Product;
import com.example.shop2.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/products")
public class AdminProductController {

    private final ProductService productService;

    public AdminProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public Result<PageResult<Product>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        return Result.ok(productService.adminPage(page, size, keyword, status));
    }

    @PostMapping
    public Result<Product> create(@Valid @RequestBody ShopDTO.ProductReq req) {
        return Result.ok(productService.adminCreate(req));
    }

    @PutMapping("/{id}")
    public Result<Product> update(@PathVariable Long id, @Valid @RequestBody ShopDTO.ProductReq req) {
        return Result.ok(productService.adminUpdate(id, req));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        productService.adminDelete(id);
        return Result.ok();
    }
}
