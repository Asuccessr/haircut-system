package com.lin.hstrade.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class OrderRefundDTO {

    @NotBlank(message = "退款原因不能为空")
    @Size(max = 255, message = "退款原因不能超过255个字符")
    private String reason;
}
