package com.lin.coupon.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class CouponBizException extends RuntimeException {

    private final HttpStatus httpStatus;
    private final Integer code;

    public CouponBizException(HttpStatus httpStatus, Integer code, String message) {
        super(message);
        this.httpStatus = httpStatus;
        this.code = code;
    }
}
