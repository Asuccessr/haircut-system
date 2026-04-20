package com.lin.hsappointment.enums;

import java.util.Arrays;

/**
 * 预约状态统一封装，业务层只判断枚举流转。
 */
public enum AppointmentStatus {
    PENDING_CONFIRM("PENDING_CONFIRM", "待商家确认"),
    CONFIRMED("CONFIRMED", "商家已确认"),
    REJECTED("REJECTED", "商家拒绝"),
    CANCELLED("CANCELLED", "已取消"),
    COMPLETED("COMPLETED", "已完成"),
    NO_SHOW("NO_SHOW", "爽约");

    private final String code;
    private final String desc;

    AppointmentStatus(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public boolean canConfirm() {
        return this == PENDING_CONFIRM;
    }

    public boolean canReject() {
        return this == PENDING_CONFIRM;
    }

    public boolean canCancel() {
        return this == PENDING_CONFIRM || this == CONFIRMED;
    }

    public boolean canComplete() {
        return this == CONFIRMED;
    }

    public boolean canNoShow() {
        return this == CONFIRMED;
    }

    public boolean canReschedule() {
        return this == PENDING_CONFIRM || this == CONFIRMED;
    }

    public boolean isOccupyingSlot() {
        return this == PENDING_CONFIRM || this == CONFIRMED;
    }

    public static AppointmentStatus of(String code) {
        return Arrays.stream(values())
                .filter(item -> item.code.equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未知预约状态：" + code));
    }
}
