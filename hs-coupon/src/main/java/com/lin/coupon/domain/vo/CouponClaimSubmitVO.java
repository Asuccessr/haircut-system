package com.lin.coupon.domain.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 领券受理结果。
 * 同步领券会直接返回 SUCCESS，秒杀券会先返回 PROCESSING。
 */
@Data
@Builder
public class CouponClaimSubmitVO {

    private Boolean accepted;
    private String requestId;
    private String requestStatus;
    private String message;
    private Long userCouponId;
}
