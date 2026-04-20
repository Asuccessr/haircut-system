package com.lin.hsappointment.enums;

/**
 * 排班启停状态。
 */
public enum ScheduleStatus {
    DISABLED(0),
    ENABLED(1);

    private final Integer code;

    ScheduleStatus(Integer code) {
        this.code = code;
    }

    public Integer getCode() {
        return code;
    }
}
