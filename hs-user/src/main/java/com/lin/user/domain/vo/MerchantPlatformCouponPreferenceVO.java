package com.lin.user.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 当前商户的平台券偏好
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantPlatformCouponPreferenceVO {

    private Boolean allowPlatformCoupons;
}
