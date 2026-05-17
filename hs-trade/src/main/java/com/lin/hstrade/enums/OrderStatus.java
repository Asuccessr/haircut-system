package com.lin.hstrade.enums;

import java.util.Arrays;

/**
 * 订单状态统一封装，避免业务层散落状态字符串。
 */
public enum OrderStatus {
    PENDING_PAYMENT("PENDING_PAYMENT", "待支付"),
    PAID("PAID", "已支付"),
    CONFIRMED("CONFIRMED", "商家已确认"),
    SERVING("SERVING", "服务中"),
    COMPLETED("COMPLETED", "已完成"),
    CANCELLED("CANCELLED", "已取消"),
    REFUNDING("REFUNDING", "退款中"),
    REFUNDED("REFUNDED", "已退款"),
    CLOSED("CLOSED", "已关闭");

    private final String code;
    private final String desc;

    OrderStatus(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public boolean canPay() {
        return this == PENDING_PAYMENT;
    }

    public boolean canUserCancel() {
        return this == PENDING_PAYMENT;
    }

    public boolean canRefund() {
        return this == PAID || this == CONFIRMED || this == SERVING;
    }

    public boolean canMerchantConfirm() {
        return this == PAID;
    }

    public boolean canServe() {
        return this == CONFIRMED;
    }

    public boolean canComplete() {
        return this == SERVING;
    }

    public boolean canAdminCancel() {
        return this != COMPLETED && this != CANCELLED && this != REFUNDED && this != CLOSED;
    }

    public static OrderStatus of(String code) {
        return Arrays.stream(values())
                .filter(item -> item.code.equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未知订单状态：" + code));
    }
}
