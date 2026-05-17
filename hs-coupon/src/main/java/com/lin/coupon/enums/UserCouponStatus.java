package com.lin.coupon.enums;

/**
 * 用户优惠券状态枚举
 * 描述用户持有的优惠券在生命周期内的流转状态
 */
public enum UserCouponStatus {
    /** 未使用：用户已领取但尚未核销 */
    UNUSED(0),
    /** 已锁定：优惠券在订单结算中被占用，待支付确认 */
    LOCKED(1),
    /** 已使用：订单已完成支付，优惠券已核销 */
    USED(2),
    /** 已过期：超过有效期或活动结束时间，自动失效 */
    EXPIRED(3);

    private final int code;

    UserCouponStatus(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    /**
     * 根据代码值匹配对应的优惠券状态
     * @param code 状态代码
     * @return 对应的枚举实例
     * @throws IllegalArgumentException 当代码值不存在时抛出
     */
    public static UserCouponStatus of(Integer code) {
        for (UserCouponStatus value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("未知的优惠券状态: " + code);
    }
}
