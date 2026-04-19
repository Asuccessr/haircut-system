package com.lin.user.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum RegisterErrorCode {

    USER_IDENTIFIER_EXISTS(HttpStatus.CONFLICT, 40900, "手机号或邮箱已注册"),
    USER_PHONE_EXISTS(HttpStatus.CONFLICT, 40901, "手机号已注册"),
    USER_EMAIL_EXISTS(HttpStatus.CONFLICT, 40902, "邮箱已注册"),
    REGISTER_IDENTIFIER_REQUIRED(HttpStatus.BAD_REQUEST, 40001, "手机号和邮箱需二选一"),
    REGISTER_IDENTIFIER_CONFLICT(HttpStatus.BAD_REQUEST, 40002, "手机号和邮箱需二选一"),
    USER_CREATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, 50011, "用户创建失败"),
    DEFAULT_ROLE_INIT_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, 50012, "默认用户角色初始化失败"),
    USER_ROLE_BIND_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, 50013, "用户角色关联失败");

    private final HttpStatus httpStatus;
    private final Integer code;
    private final String message;

    public BizException toException() {
        return new BizException(httpStatus, code, message);
    }
}
