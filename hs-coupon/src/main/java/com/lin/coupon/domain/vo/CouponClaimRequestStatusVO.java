package com.lin.coupon.domain.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 领券请求轮询结果。
 */
@Data
@Builder
public class CouponClaimRequestStatusVO {

    private String requestId;
    private String requestStatus;
    private String message;
    private Long userCouponId;
}
