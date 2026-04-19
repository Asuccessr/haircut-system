package com.lin.user.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * 登录与鉴权相关错误码
 */
@Getter
@AllArgsConstructor
public enum AuthErrorCode {

    LOGIN_IDENTIFIER_REQUIRED(HttpStatus.BAD_REQUEST, 40011, "用户名、手机号、邮箱必须填写一个"),
    LOGIN_IDENTIFIER_CONFLICT(HttpStatus.BAD_REQUEST, 40012, "用户名、手机号、邮箱只能填写一个"),
    PASSWORD_REQUIRED(HttpStatus.BAD_REQUEST, 40013, "密码不能为空"),
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, 40101, "账号或密码错误"),
    TOKEN_INVALID(HttpStatus.UNAUTHORIZED, 40102, "登录已过期，请重新登录"),
    ACCOUNT_DISABLED(HttpStatus.FORBIDDEN, 40301, "账号已被禁用");

    private final HttpStatus httpStatus;
    private final Integer code;
    private final String message;

    public AuthException toException() {
        return new AuthException(httpStatus, code, message);
    }
}
