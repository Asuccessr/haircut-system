package com.lin.user.exception;

import org.springframework.http.HttpStatus;

// 统一承载登录和鉴权阶段的业务异常
public class AuthException extends BizException {

    public AuthException(HttpStatus httpStatus, Integer code, String message) {
        super(httpStatus, code, message);
    }
}
