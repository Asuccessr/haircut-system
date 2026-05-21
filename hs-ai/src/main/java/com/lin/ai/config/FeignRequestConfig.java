package com.lin.ai.config;

import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Configuration
public class FeignRequestConfig {

    @Bean
    public RequestInterceptor authorizationForwardInterceptor() {
        return template -> {
            // 优先从 FeignTokenHolder 读取（Tool Calling 异步线程场景）
            String authorization = FeignTokenHolder.get();

            // 兜底：从原始 HTTP 请求读取（普通同步请求场景）
            if (authorization == null || authorization.isBlank()) {
                ServletRequestAttributes attributes =
                        (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
                if (attributes != null) {
                    HttpServletRequest request = attributes.getRequest();
                    authorization = request.getHeader("Authorization");
                }
            }

            if (authorization != null && !authorization.isBlank()) {
                // AI 助手转调其他服务时继续沿用当前登录态。
                template.header("Authorization", authorization);
            }
        };
    }
}
