package com.lin.coupon.domain.dto.internal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CouponConsumeRequest {

    @NotNull(message = "用户优惠券ID不能为空")
    private Long userCouponId;

    @NotBlank(message = "订单号不能为空")
    private String orderNo;
}
