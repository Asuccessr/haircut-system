package com.lin.coupon.client.dto;

import lombok.Data;

/**
 * 商户平台券偏好远程响应
 */
@Data
public class MerchantPlatformCouponPreferenceDTO {

    private Long merchantId;

    private Boolean allowPlatformCoupons;
}
