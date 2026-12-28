package com.example.shop2.util;

import com.example.shop2.common.BizException;

/**
 * 当前登录用户上下文（由 AuthInterceptor 在请求开始时写入、结束时清理）
 */
public class UserContext {

    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> ROLE = new ThreadLocal<>();

    public static void set(Long userId, String role) {
        USER_ID.set(userId);
        ROLE.set(role);
    }

    public static Long userId() {
        Long id = USER_ID.get();
        if (id == null) {
            throw new BizException(401, "未登录");
        }
        return id;
    }

    public static String role() {
        return ROLE.get();
    }

    public static boolean isAdmin() {
        return "ADMIN".equals(ROLE.get());
    }

    public static void clear() {
        USER_ID.remove();
        ROLE.remove();
    }
}
