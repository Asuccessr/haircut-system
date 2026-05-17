package com.lin.coupon.domain.dto.internal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CouponSelectedCalculateRequest {

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @NotNull(message = "商家ID不能为空")
    private Long merchantId;

    @NotNull(message = "用户优惠券ID不能为空")
    private Long userCouponId;

    @NotNull(message = "订单总金额不能为空")
    @DecimalMin(value = "0.00", inclusive = false, message = "订单总金额必须大于0")
    private BigDecimal totalOrderAmount;
}
