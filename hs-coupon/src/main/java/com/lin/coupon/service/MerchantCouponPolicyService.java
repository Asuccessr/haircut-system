package com.lin.coupon.service;

import com.lin.coupon.client.MerchantPolicyClient;
import com.lin.coupon.client.dto.MerchantPlatformCouponPreferenceDTO;
import com.lin.coupon.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 商户平台券策略服务
 * 负责统一封装平台券开关查询与兜底逻辑。
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class MerchantCouponPolicyService {

    private static final Long PLATFORM_MERCHANT_ID = 0L;

    private final MerchantPolicyClient merchantPolicyClient;

    /**
     * 平台券开关默认开启，远程异常时按默认值兜底，避免影响正常下单链路。
     */
    public boolean allowPlatformCoupons(Long merchantId) {
        if (merchantId == null || merchantId <= 0 || merchantId.equals(PLATFORM_MERCHANT_ID)) {
            return true;
        }
        try {
            ApiResponse<MerchantPlatformCouponPreferenceDTO> response = merchantPolicyClient.getPlatformCouponPreference(merchantId);
            if (response == null || response.getCode() != 200 || response.getData() == null) {
                return true;
            }
            return !Boolean.FALSE.equals(response.getData().getAllowPlatformCoupons());
        } catch (Exception exception) {
            log.warn("查询商户平台券开关失败，按默认开启处理，merchantId={}", merchantId, exception);
            return true;
        }
    }
}
