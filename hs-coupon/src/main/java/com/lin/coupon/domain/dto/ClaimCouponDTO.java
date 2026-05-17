package com.lin.coupon.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ClaimCouponDTO {

    @NotNull(message = "优惠券模板ID不能为空")
    private Long templateId;
}
