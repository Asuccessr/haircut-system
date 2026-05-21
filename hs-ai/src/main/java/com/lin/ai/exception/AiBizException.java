package com.lin.ai.exception;

import lombok.Getter;

@Getter
public class AiBizException extends RuntimeException {

    private final int code;
    private final int httpStatus;

    public AiBizException(int code, String message, int httpStatus) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
    }
}
