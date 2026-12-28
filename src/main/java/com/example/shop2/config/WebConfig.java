package com.example.shop2.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;
    private final TryOnProperties tryOnProperties;

    public WebConfig(AuthInterceptor authInterceptor, TryOnProperties tryOnProperties) {
        this.authInterceptor = authInterceptor;
        this.tryOnProperties = tryOnProperties;
    }

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/health",
                        "/api/auth/**",
                        "/api/products/**",
                        "/api/categories/**"
                );
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    /**
     * 试穿图片静态访问：/uploads/tryon/{file} → 本地 uploads/tryon 目录
     * 注意：Spring 的 location 拼接的是通配符匹配部分，所以 pattern 必须与目录对齐到 /uploads/tryon/**
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path dir = Paths.get(tryOnProperties.getUploadDir()).toAbsolutePath().normalize();
        try {
            java.nio.file.Files.createDirectories(dir);
        } catch (Exception ignore) {
            // 启动时建目录失败不影响启动，上传时会再尝试创建
        }
        String location = dir.toUri().toString();
        if (!location.endsWith("/")) {
            location += "/";
        }
        registry.addResourceHandler("/uploads/tryon/**")
                .addResourceLocations(location);
    }
}
