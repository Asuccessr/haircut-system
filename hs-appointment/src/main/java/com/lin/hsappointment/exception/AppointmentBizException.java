package com.lin.hsappointment.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class AppointmentBizException extends RuntimeException {

    private final HttpStatus httpStatus;
    private final Integer code;

    public AppointmentBizException(HttpStatus httpStatus, Integer code, String message) {
        super(message);
        this.httpStatus = httpStatus;
        this.code = code;
    }
}
