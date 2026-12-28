package com.example.shop2.controller;

import com.example.shop2.common.Result;
import com.example.shop2.dto.AuthDTO;
import com.example.shop2.entity.User;
import com.example.shop2.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public Result<User> register(@Valid @RequestBody AuthDTO.RegisterReq req) {
        return Result.ok(userService.register(req));
    }

    @PostMapping("/login")
    public Result<AuthDTO.LoginResp> login(@Valid @RequestBody AuthDTO.LoginReq req) {
        return Result.ok(userService.login(req));
    }
}
