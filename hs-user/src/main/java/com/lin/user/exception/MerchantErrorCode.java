package com.lin.user.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum MerchantErrorCode {

    MERCHANT_NOT_FOUND(HttpStatus.NOT_FOUND, 40401, "当前账号下暂无商户信息"),
    MERCHANT_ALREADY_EXISTS(HttpStatus.CONFLICT, 40911, "当前账号已完成商家入驻"),
    MERCHANT_CREATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, 50031, "商户创建失败"),
    MERCHANT_ROLE_INIT_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, 50032, "商户角色初始化失败"),
    MERCHANT_ROLE_BIND_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, 50033, "商户角色绑定失败");

    public final HttpStatus httpStatus;
    public final Integer code;
    public final String message;

    public BizException toException() {
        return new BizException(httpStatus, code, message);
    }
}
