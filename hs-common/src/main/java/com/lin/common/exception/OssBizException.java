package com.lin.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class OssBizException extends RuntimeException {

    private final HttpStatus httpStatus;
    private final Integer code;

    public OssBizException(HttpStatus httpStatus, Integer code, String message) {
        super(message);
        this.httpStatus = httpStatus;
        this.code = code;
    }
}
