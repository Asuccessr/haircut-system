package com.lin.user.config;

import com.lin.user.exception.BizException;
import com.lin.user.exception.RegisterErrorCode;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    
    @Data
    public static class ApiResponse {
        private Integer code;
        private String message;
        private Object data;
        
        public static ApiResponse error(Integer code, String message) {
            ApiResponse response = new ApiResponse();
            response.setCode(code);
            response.setMessage(message);
            return response;
        }
        
        public static ApiResponse success(Object data) {
            ApiResponse response = new ApiResponse();
            response.setCode(200);
            response.setMessage("成功");
            response.setData(data);
            return response;
        }
    }
    
    /**
     * 处理运行时异常
     */
    @ExceptionHandler(BizException.class)
    public ResponseEntity<com.lin.user.domain.response.ApiResponse<Void>> handleBizException(BizException e) {
        log.warn("Business exception: code={}, message={}", e.getCode(), e.getMessage());
        com.lin.user.domain.response.ApiResponse<Void> response =
                com.lin.user.domain.response.ApiResponse.error(e.getCode(), e.getMessage());
        return ResponseEntity.status(e.getHttpStatus()).body(response);
    }

    /**
     * 处理唯一约束冲突
     */
    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<com.lin.user.domain.response.ApiResponse<Void>> handleDuplicateKeyException(DuplicateKeyException e) {
        log.warn("Duplicate key exception during request", e);
        RegisterErrorCode errorCode = resolveDuplicateKeyError(e);
        com.lin.user.domain.response.ApiResponse<Void> response =
                com.lin.user.domain.response.ApiResponse.error(errorCode.getCode(), errorCode.getMessage());
        return ResponseEntity.status(errorCode.getHttpStatus()).body(response);
    }
    
    /**
     * 处理所有其他异常
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleException(Exception e) {
        log.error("Unhandled exception", e);
        if (e != null) {
            com.lin.user.domain.response.ApiResponse<Void> response =
                    com.lin.user.domain.response.ApiResponse.error(500, "服务器内部错误，请稍后重试");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
            /*
            ApiResponse response = ApiResponse.error(500, "服务器内部错误，请稍后重试");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
            */
        }
        ApiResponse response = ApiResponse.error(500, "服务器内部错误");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
    private RegisterErrorCode resolveDuplicateKeyError(DuplicateKeyException e) {
        String message = e.getMostSpecificCause() != null ? e.getMostSpecificCause().getMessage() : e.getMessage();
        if (message == null) {
            return RegisterErrorCode.USER_IDENTIFIER_EXISTS;
        }

        String normalizedMessage = message.toLowerCase();
        if (normalizedMessage.contains("phone")) {
            return RegisterErrorCode.USER_PHONE_EXISTS;
        }
        if (normalizedMessage.contains("email")) {
            return RegisterErrorCode.USER_EMAIL_EXISTS;
        }
        return RegisterErrorCode.USER_IDENTIFIER_EXISTS;
    }
}
