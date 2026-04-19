package com.lin.user.config;

import com.lin.user.domain.dto.UserLoginDTO;
import com.lin.user.domain.response.ApiResponse;
import com.lin.user.exception.BizException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void shouldReturnBusinessStatusAndMessage() {
        BizException exception = new BizException(HttpStatus.CONFLICT, 40911, "当前账号已完成商家入驻");

        ResponseEntity<ApiResponse<Void>> response = handler.handleBizException(exception);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(40911, response.getBody().getCode());
        assertEquals("当前账号已完成商家入驻", response.getBody().getMessage());
    }

    @Test
    void shouldReturnValidationMessageForBindException() {
        BindException exception = new BindException(new UserLoginDTO(), "userLoginDTO");
        exception.rejectValue("passwordHash", "NotBlank", "密码不能为空");

        ResponseEntity<ApiResponse<Void>> response = handler.handleBindException(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().getCode());
        assertEquals("密码不能为空", response.getBody().getMessage());
    }
}
