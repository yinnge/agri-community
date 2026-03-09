package com.agri.web.interceptor;

import cn.hutool.core.util.StrUtil;
import com.agri.common.context.UserContext;
import com.agri.common.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtils jwtUtils;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if(!(handler instanceof HandlerMethod)) return true; // 放行跨域预检

        // 1. 获取 Token
        String token = request.getHeader("Authorization");

        if (StrUtil.isBlank(token)) {
            token = request.getParameter("token"); // 兼容 SSE
        }

        // 2. 去掉 Bearer 前缀
        if (StrUtil.isNotBlank(token) && token.startsWith("Bearer ")) {
            token = token.substring(7); // 🔥 重点检查这里！
        }

        if (StrUtil.isBlank(token)) {
                    response.setStatus(401);
            return false;
        }

        try {
            // 3. 解析 Token 拿到 ID
            Claims claims = jwtUtils.getClaims(token);

            Long userId = claims.get("userId", Long.class);

            // 4. 存入 ThreadLocal
            UserContext.setUserId(userId); // 🔥 必须有这一步！

            return true;
        } catch (Exception e) {

            e.printStackTrace(); // 🔥 打印报错堆栈！看看是 ExpiredJwtException 还是 SignatureException
            response.setStatus(401);
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 请求结束，清理线程变量，防止内存泄漏
        UserContext.remove();
    }
}