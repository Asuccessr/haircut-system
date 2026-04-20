package com.lin.hsappointment.exception;

import org.springframework.http.HttpStatus;

public enum AppointmentErrorCode {
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, 40101, "请先登录后再操作"),
    MERCHANT_REQUIRED(HttpStatus.UNAUTHORIZED, 40102, "获取商户身份失败，请重新登录后重试"),
    ADMIN_FORBIDDEN(HttpStatus.FORBIDDEN, 40301, "当前账号没有管理员权限"),
    APPOINTMENT_FORBIDDEN(HttpStatus.FORBIDDEN, 40302, "无权操作该预约"),
    SERVICE_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, 40001, "服务不可预约"),
    HOME_SERVICE_NOT_SUPPORTED(HttpStatus.BAD_REQUEST, 40002, "该服务不支持上门服务"),
    SCHEDULE_INVALID(HttpStatus.BAD_REQUEST, 40003, "排班时间不合法"),
    APPOINTMENT_TIME_INVALID(HttpStatus.BAD_REQUEST, 40004, "预约时间不合法"),
    APPOINTMENT_NOT_FOUND(HttpStatus.NOT_FOUND, 40401, "预约不存在"),
    SCHEDULE_NOT_FOUND(HttpStatus.NOT_FOUND, 40402, "排班不存在"),
    SLOT_CONFLICT(HttpStatus.CONFLICT, 40901, "当前时间段已被预约，请选择其他时间"),
    STATUS_CONFLICT(HttpStatus.CONFLICT, 40902, "当前预约状态不允许该操作"),
    LOCK_FAILED(HttpStatus.CONFLICT, 40903, "当前预约人数较多，请稍后重试"),
    REMOTE_SERVICE_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, 50001, "远程服务调用失败，请稍后重试"),
    SAVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, 50002, "保存预约数据失败，请稍后重试");

    private final HttpStatus httpStatus;
    private final Integer code;
    private final String message;

    AppointmentErrorCode(HttpStatus httpStatus, Integer code, String message) {
        this.httpStatus = httpStatus;
        this.code = code;
        this.message = message;
    }

    public AppointmentBizException toException() {
        return new AppointmentBizException(httpStatus, code, message);
    }
}
