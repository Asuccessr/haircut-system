
package com.lin.coupon.enums;

/**
 * 优惠券有效期限类型
 */
public enum CouponValidType {
    /** 固定时间范围有效 */
    FIXED_RANGE(1),
    /** 领取后 N 天内有效（动态有效期） */
    RECEIVE_DAYS(3);

    private final int code;

    CouponValidType(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    /**
     * 根据代码值获取对应的枚举实例
     */
    public static CouponValidType of(Integer code) {
        for (CouponValidType value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown valid type: " + code);
    }
}