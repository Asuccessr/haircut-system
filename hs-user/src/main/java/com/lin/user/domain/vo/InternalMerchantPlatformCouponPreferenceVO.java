package com.lin.user.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 提供给内部服务使用的商户平台券偏好
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InternalMerchantPlatformCouponPreferenceVO {

    private Long merchantId;

    private Boolean allowPlatformCoupons;
}
