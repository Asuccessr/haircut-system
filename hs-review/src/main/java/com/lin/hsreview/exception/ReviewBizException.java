package com.lin.hsreview.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class ReviewBizException extends RuntimeException {

    private final HttpStatus httpStatus;
    private final Integer code;

    public ReviewBizException(HttpStatus httpStatus, Integer code, String message) {
        super(message);
        this.httpStatus = httpStatus;
        this.code = code;
    }
}
