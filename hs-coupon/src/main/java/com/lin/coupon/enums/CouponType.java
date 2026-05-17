package com.lin.coupon.enums;
/**
 * 优惠券类型枚举
 * 定义平台支持的优惠券减免规则类型
 */
public enum CouponType {
    /** 满减券：订单金额满足指定门槛后减免固定金额 */
    FULL_REDUCTION(1),
    /** 折扣券：按指定比例（如8折）对订单金额进行打折 */
    DISCOUNT(2),
    /** 现金券：无门槛直接抵扣指定金额（通常用于新人礼包或补偿） */
    CASH(3);

    private final int code;

    CouponType(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    /**
     * 根据代码值匹配对应的优惠券类型
     * @param code 优惠券类型代码
     * @return 对应的枚举实例
     * @throws IllegalArgumentException 当代码值不存在时抛出
     */
    public static CouponType of(Integer code) {
        for (CouponType value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("没有该类型优惠劵: " + code);
    }
}
