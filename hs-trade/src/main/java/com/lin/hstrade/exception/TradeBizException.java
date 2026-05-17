package com.lin.hstrade.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class TradeBizException extends RuntimeException {

    private final HttpStatus httpStatus;
    private final Integer code;

    public TradeBizException(HttpStatus httpStatus, Integer code, String message) {
        super(message);
        this.httpStatus = httpStatus;
        this.code = code;
    }
}
