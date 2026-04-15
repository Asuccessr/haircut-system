package com.lin.user.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum MerchantErrorCode {

    MERCHANT_NOT_FOUND(HttpStatus.NOT_FOUND, 40401, "当前账号下暂无商户信息"),
    MERCHANT_ALREADY_EXISTS(HttpStatus.CONFLICT, 40911, "当前账号已完成商家入驻");

    private final HttpStatus httpStatus;
    private final Integer code;
    private final String message;

    // 转成统一业务异常，交给全局异常处理器返回给前端
    public BizException toException() {
        return new BizException(httpStatus, code, message);
    }
}
