package com.lin.hstrade.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OrderPayDTO {

    @NotBlank(message = "支付渠道不能为空")
    private String payChannel;
}
