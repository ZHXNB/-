package com.example.shop2.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.shop2.common.BizException;
import com.example.shop2.dto.AuthDTO;
import com.example.shop2.dto.ShopDTO;
import com.example.shop2.entity.User;
import com.example.shop2.mapper.UserMapper;
import com.example.shop2.util.JwtUtil;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class UserService {

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder encoder;
    private final JwtUtil jwtUtil;

    public UserService(UserMapper userMapper, BCryptPasswordEncoder encoder, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.encoder = encoder;
        this.jwtUtil = jwtUtil;
    }

    public User register(AuthDTO.RegisterReq req) {
        Long cnt = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, req.username()));
        if (cnt != null && cnt > 0) {
            throw new BizException(409, "用户名已存在");
        }
        if (req.phone() != null && !req.phone().isBlank()) {
            Long phoneCnt = userMapper.selectCount(new LambdaQueryWrapper<User>()
                    .eq(User::getPhone, req.phone()));
            if (phoneCnt != null && phoneCnt > 0) {
                throw new BizException(409, "手机号已被注册");
            }
        }

        User u = new User();
        u.setUsername(req.username());
        u.setPassword(encoder.encode(req.password()));
        u.setPhone(req.phone() == null || req.phone().isBlank() ? null : req.phone());
        u.setNickname(req.nickname() == null || req.nickname().isBlank() ? req.username() : req.nickname());
        u.setRole("USER");
        userMapper.insert(u);
        return u;
    }

    public AuthDTO.LoginResp login(AuthDTO.LoginReq req) {
        User u = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, req.username()));
        if (u == null || !encoder.matches(req.password(), u.getPassword())) {
            throw new BizException(401, "用户名或密码错误");
        }
        String token = jwtUtil.generate(u.getId(), u.getUsername(), u.getRole());
        return new AuthDTO.LoginResp(token, u);
    }

    public User profile(Long userId) {
        User u = userMapper.selectById(userId);
        if (u == null) {
            throw new BizException(404, "用户不存在");
        }
        return u;
    }

    public User updateProfile(Long userId, ShopDTO.ProfileReq req) {
        User u = userMapper.selectById(userId);
        if (u == null) {
            throw new BizException(404, "用户不存在");
        }
        if (req.nickname() != null) {
            u.setNickname(req.nickname());
        }
        if (req.avatar() != null) {
            u.setAvatar(req.avatar());
        }
        u.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(u);
        return u;
    }
}
