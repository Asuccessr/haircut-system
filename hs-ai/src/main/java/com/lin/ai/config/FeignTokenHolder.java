package com.lin.ai.config;

/**
 * Feign 请求 Token 线程变量持有者
 * <p>
 * 解决 Spring AI Tool Calling 在 Reactor/异步线程中无法通过
 * {@link org.springframework.web.context.request.RequestContextHolder}
 * 获取原始 HTTP 请求的问题。
 * <br>
 * 在工具方法执行前，将 Authorization token 设置到当前线程；
 * 工具方法执行后立即清除，防止内存泄漏。
 * </p>
 *
 * @author lin
 * @since 2026-05-21
 */
public final class FeignTokenHolder {

    private static final ThreadLocal<String> TOKEN_HOLDER = new ThreadLocal<>();

    private FeignTokenHolder() {
    }

    public static void set(String token) {
        TOKEN_HOLDER.set(token);
    }

    public static String get() {
        return TOKEN_HOLDER.get();
    }

    public static void clear() {
        TOKEN_HOLDER.remove();
    }
}
