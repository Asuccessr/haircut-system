package com.lin.hstrade.exception;

import org.springframework.http.HttpStatus;

public enum TradeErrorCode {
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, 40101, "请先登录后再操作"),
    MERCHANT_REQUIRED(HttpStatus.UNAUTHORIZED, 40102, "获取商户身份失败，请重新登录后重试"),
    ADMIN_FORBIDDEN(HttpStatus.FORBIDDEN, 40301, "当前账号没有管理员权限"),
    ORDER_FORBIDDEN(HttpStatus.FORBIDDEN, 40302, "无权操作该订单"),
    APPOINTMENT_NOT_TRADABLE(HttpStatus.BAD_REQUEST, 40001, "当前预约状态不允许下单"),
    SERVICE_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, 40002, "服务不可交易"),
    PAY_CHANNEL_UNSUPPORTED(HttpStatus.BAD_REQUEST, 40003, "当前支付渠道暂不支持"),
    ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, 40401, "订单不存在"),
    PAYMENT_NOT_FOUND(HttpStatus.NOT_FOUND, 40402, "支付记录不存在"),
    REFUND_NOT_FOUND(HttpStatus.NOT_FOUND, 40403, "退款记录不存在"),
    CREATE_REQUEST_NOT_FOUND(HttpStatus.NOT_FOUND, 40404, "建单请求不存在或已过期"),
    ORDER_ALREADY_EXISTS(HttpStatus.CONFLICT, 40901, "该预约已创建订单，请勿重复提交"),
    ORDER_STATUS_CONFLICT(HttpStatus.CONFLICT, 40902, "当前订单状态不允许该操作"),
    PAYMENT_STATUS_CONFLICT(HttpStatus.CONFLICT, 40903, "当前支付状态不允许该操作"),
    REFUND_STATUS_CONFLICT(HttpStatus.CONFLICT, 40904, "当前退款状态不允许该操作"),
    IDEMPOTENT_LOCK_FAILED(HttpStatus.CONFLICT, 40905, "操作过于频繁，请稍后重试"),
    REMOTE_SERVICE_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, 50001, "远程服务调用失败，请稍后重试"),
    SAVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, 50002, "保存交易数据失败，请稍后重试");

    private final HttpStatus httpStatus;
    private final Integer code;
    private final String message;

    TradeErrorCode(HttpStatus httpStatus, Integer code, String message) {
        this.httpStatus = httpStatus;
        this.code = code;
        this.message = message;
    }

    public TradeBizException toException() {
        return new TradeBizException(httpStatus, code, message);
    }

    public TradeBizException toException(String message) {
        return new TradeBizException(httpStatus, code, message);
    }
}
