package com.agri.web.config;

import com.agri.web.interceptor.AuthInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**") // 拦截所有接口
                .excludePathPatterns(
                        "/api/user/login",     // 放行登录
                        "/api/user/register",  // 放行注册
                        "/api/file/upload", // ★★★ 记得把上传接口放行！
                        "/api/test/**",        // 放行测试接口
                        "/doc.html",           // 放行 Swagger
                        "/swagger-ui/**",
                        "/v3/api-docs/**"
                );
    }

    // ★★★ 新增：资源映射配置
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 映射路径：/uploads/**
        // 物理路径：file:C:/uploads/  (注意 file: 前缀和最后的斜杠)
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:D:/uploads/");
    }
}