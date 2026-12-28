package com.example.shop2.controller;

import com.example.shop2.common.Result;
import com.example.shop2.dto.ShopDTO;
import com.example.shop2.entity.User;
import com.example.shop2.service.UserService;
import com.example.shop2.util.UserContext;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/profile")
    public Result<User> profile() {
        return Result.ok(userService.profile(UserContext.userId()));
    }

    @PutMapping("/profile")
    public Result<User> updateProfile(@Valid @RequestBody ShopDTO.ProfileReq req) {
        return Result.ok(userService.updateProfile(UserContext.userId(), req));
    }
}
