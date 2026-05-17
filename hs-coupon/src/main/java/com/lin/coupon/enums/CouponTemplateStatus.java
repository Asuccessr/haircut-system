package com.lin.coupon.enums;

/**
 * 优惠券模板状态枚举
 * 定义优惠券模板（活动批次）在生命周期内的管理与运行状态
 */
public enum CouponTemplateStatus {
    /** 未开始：模板已创建但尚未到达计划发放时间 */
    NOT_STARTED(0),
    /** 进行中：模板处于活跃期，用户可正常领取或使用 */
    ACTIVE(1),
    /** 已暂停：管理员手动挂起模板，暂停发放与核销（通常用于活动调整或风险控制） */
    PAUSED(2),
    /** 已结束：到达计划结束时间或库存耗尽，模板彻底关闭 */
    ENDED(3);

    private final int code;

    CouponTemplateStatus(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    /**
     * 根据代码值匹配对应的模板状态
     * @param code 状态代码
     * @return 对应的枚举实例
     * @throws IllegalArgumentException 当代码值不存在时抛出
     */
    public static CouponTemplateStatus of(Integer code) {
        for (CouponTemplateStatus value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown template status: " + code);
    }
}
