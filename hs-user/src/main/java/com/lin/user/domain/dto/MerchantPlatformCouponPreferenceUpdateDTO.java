package com.lin.user.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 商户平台券开关更新请求
 */
@Data
public class MerchantPlatformCouponPreferenceUpdateDTO {

    @NotNull(message = "平台券开关不能为空")
    private Boolean allowPlatformCoupons;
}
