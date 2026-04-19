package com.lin.common.config;

import com.lin.common.exception.OssBizException;
import com.lin.common.utils.ApiResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.lin.common.controller")
public class OssExceptionHandler {

    @ExceptionHandler(OssBizException.class)
    public ResponseEntity<ApiResponse<Void>> handleOssBizException(OssBizException exception) {
        return ResponseEntity.status(exception.getHttpStatus())
                .body(ApiResponse.error(exception.getCode(), exception.getMessage()));
    }
}
