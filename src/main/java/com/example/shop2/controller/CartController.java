package com.example.shop2.controller;

import com.example.shop2.common.Result;
import com.example.shop2.dto.ShopDTO;
import com.example.shop2.service.CartService;
import com.example.shop2.util.UserContext;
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
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public Result<CartService.CartView> view() {
        return Result.ok(cartService.view(UserContext.userId()));
    }

    @PostMapping("/items")
    public Result<CartService.CartView> add(@Valid @RequestBody ShopDTO.CartAddReq req) {
        return Result.ok(cartService.add(UserContext.userId(), req.skuId(), req.quantity()));
    }

    @PutMapping("/items/{id}")
    public Result<CartService.CartView> update(@PathVariable Long id, @RequestBody ShopDTO.CartUpdateReq req) {
        return Result.ok(cartService.update(UserContext.userId(), id, req.quantity(), req.selected()));
    }

    @PutMapping("/select-all")
    public Result<CartService.CartView> selectAll(@RequestParam(defaultValue = "1") int selected) {
        return Result.ok(cartService.selectAll(UserContext.userId(), selected));
    }

    @DeleteMapping("/items/{id}")
    public Result<CartService.CartView> remove(@PathVariable Long id) {
        return Result.ok(cartService.remove(UserContext.userId(), id));
    }

    @DeleteMapping("/clear")
    public Result<CartService.CartView> clear() {
        return Result.ok(cartService.clear(UserContext.userId()));
    }

    @PostMapping("/merge")
    public Result<CartService.CartView> merge(@RequestBody ShopDTO.CartMergeReq req) {
        return Result.ok(cartService.merge(UserContext.userId(), req.items()));
    }
}
