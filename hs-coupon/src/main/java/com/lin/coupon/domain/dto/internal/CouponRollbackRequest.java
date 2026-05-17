package com.lin.coupon.domain.dto.internal;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CouponRollbackRequest {

    @NotBlank(message = "订单号不能为空")
    private String orderNo;

    private String reason;
}
