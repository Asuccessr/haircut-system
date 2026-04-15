package com.lin.user.constants;

public class userConstants {
    // Redis 中登录会话的 key 前缀
    public static final String USER_LOGIN_TOKEN = "user:login:";
    // 前端传递 token 的标准请求头
    public static final String AUTHORIZATION_HEADER = "Authorization";
    // 兼容常见的 Bearer token 传参格式
    public static final String BEARER_PREFIX = "Bearer ";
    // 登录态有效期，单位为秒
    public static final Long USER_LOGIN_TOKEN_EXPIRE = 3600L;
}
