package com.lin.coupon.client;

import com.lin.coupon.client.dto.MerchantPlatformCouponPreferenceDTO;
import com.lin.coupon.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 商户平台券策略内部客户端
 */
@FeignClient(contextId = "couponMerchantPolicyClient", name = "hs-user")
public interface MerchantPolicyClient {

    @GetMapping("/internal/merchants/{merchantId}/platform-coupon-preference")
    ApiResponse<MerchantPlatformCouponPreferenceDTO> getPlatformCouponPreference(@PathVariable("merchantId") Long merchantId);
}
