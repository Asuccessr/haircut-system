package com.lin.hstrade.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PaymentCallbackDTO {

    @NotBlank(message = "支付流水号不能为空")
    private String payNo;

    private String thirdPartyTradeNo;

    private Boolean success = true;

    private String failReason;

    private String notifyContent;
}
