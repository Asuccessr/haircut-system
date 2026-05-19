package com.lin.coupon.enums;

/**
 * 优惠券发放模式。
 * NORMAL 表示普通同步领券，SECKILL 表示秒杀异步领券。
 */
public enum CouponIssueMode {
    NORMAL,
    SECKILL;

    public static CouponIssueMode of(String code) {
        if (code == null || code.isBlank()) {
            return NORMAL;
        }
        return CouponIssueMode.valueOf(code.trim().toUpperCase());
    }
}
