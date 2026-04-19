package com.lin.hscatalog.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class CatalogBizException extends RuntimeException {

    private final HttpStatus httpStatus;
    private final Integer code;

    public CatalogBizException(HttpStatus httpStatus, Integer code, String message) {
        super(message);
        this.httpStatus = httpStatus;
        this.code = code;
    }
}
