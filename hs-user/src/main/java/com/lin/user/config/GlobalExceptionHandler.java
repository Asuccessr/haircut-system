package com.lin.user.config;

import com.lin.user.domain.response.ApiResponse;
import com.lin.user.exception.BizException;
import com.lin.user.exception.MerchantErrorCode;
import com.lin.user.exception.RegisterErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.validation.ConstraintViolationException;
import java.util.List;

/**
 * 全局异常处理器
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResponse<Void>> handleBizException(BizException e) {
        log.warn("Business exception: code={}, message={}", e.getCode(), e.getMessage());
        return ResponseEntity.status(e.getHttpStatus()).body(ApiResponse.error(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(400, extractValidationMessage(e.getBindingResult().getFieldErrors())));
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiResponse<Void>> handleBindException(BindException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(400, extractValidationMessage(e.getBindingResult().getFieldErrors())));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolationException(ConstraintViolationException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(400, e.getMessage()));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ApiResponse<Void>> handleDuplicateKeyException(DuplicateKeyException e) {
        log.warn("Duplicate key exception during request", e);
        if (isMerchantDuplicate(e)) {
            return ResponseEntity.status(MerchantErrorCode.MERCHANT_ALREADY_EXISTS.getHttpStatus())
                    .body(ApiResponse.error(MerchantErrorCode.MERCHANT_ALREADY_EXISTS.getCode(), MerchantErrorCode.MERCHANT_ALREADY_EXISTS.getMessage()));
        }
        RegisterErrorCode errorCode = resolveDuplicateKeyError(e);
        return ResponseEntity.status(errorCode.getHttpStatus())
                .body(ApiResponse.error(errorCode.getCode(), errorCode.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(Exception e) {
        log.error("Unhandled exception", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(500, "服务器内部错误，请稍后重试"));
    }

    private String extractValidationMessage(List<FieldError> fieldErrors) {
        if (fieldErrors == null || fieldErrors.isEmpty()) {
            return "请求参数不合法";
        }
        return fieldErrors.get(0).getDefaultMessage();
    }

    private boolean isMerchantDuplicate(DuplicateKeyException e) {
        String message = resolveMostSpecificMessage(e).toLowerCase();
        return message.contains("merchant") && message.contains("user_id");
    }

    private RegisterErrorCode resolveDuplicateKeyError(DuplicateKeyException e) {
        String normalizedMessage = resolveMostSpecificMessage(e).toLowerCase();
        if (normalizedMessage.contains("phone")) {
            return RegisterErrorCode.USER_PHONE_EXISTS;
        }
        if (normalizedMessage.contains("email")) {
            return RegisterErrorCode.USER_EMAIL_EXISTS;
        }
        return RegisterErrorCode.USER_IDENTIFIER_EXISTS;
    }

    private String resolveMostSpecificMessage(DuplicateKeyException e) {
        if (e.getMostSpecificCause() != null && e.getMostSpecificCause().getMessage() != null) {
            return e.getMostSpecificCause().getMessage();
        }
        return e.getMessage() == null ? "" : e.getMessage();
    }
}
