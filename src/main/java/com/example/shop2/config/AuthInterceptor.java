package com.example.shop2.config;

import com.example.shop2.util.JwtUtil;
import com.example.shop2.util.UserContext;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    public AuthInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        // 放行预检请求
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String auth = request.getHeader("Authorization");
        String token = null;
        if (auth != null && auth.startsWith("Bearer ")) {
            token = auth.substring(7);
        }
        // 也兼容从 query 参数取 token（便于调试）
        if (token == null) {
            token = request.getParameter("token");
        }

        Claims claims = token == null ? null : jwtUtil.parse(token);
        if (claims == null) {
            writeJson(response, 401, "未登录或登录已过期");
            return false;
        }

        Long userId = Long.valueOf(claims.getSubject());
        String role = String.valueOf(claims.get("role"));
        UserContext.set(userId, role);

        // 管理接口仅管理员可访问
        String path = request.getRequestURI();
        if (path.startsWith("/api/admin/") && !"ADMIN".equals(role)) {
            writeJson(response, 403, "无权限：仅管理员可操作");
            UserContext.clear();
            return false;
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
                                Exception ex) {
        UserContext.clear();
    }

    private void writeJson(HttpServletResponse response, int code, String message) throws Exception {
        response.setStatus(code);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        String body = "{\"code\":" + code + ",\"message\":\"" + message + "\",\"data\":null}";
        response.getWriter().write(body);
    }
}
