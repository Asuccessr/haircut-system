package com.lin.coupon.exception;

import org.springframework.http.HttpStatus;

public enum CouponErrorCode {
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, 40101, "请先登录后再操作"),
    MERCHANT_REQUIRED(HttpStatus.UNAUTHORIZED, 40102, "获取商户身份失败，请重新登录后重试"),
    ADMIN_FORBIDDEN(HttpStatus.FORBIDDEN, 40301, "当前账号没有管理员权限"),
    TEMPLATE_NOT_FOUND(HttpStatus.NOT_FOUND, 40401, "优惠券模板不存在"),
    TEMPLATE_FORBIDDEN(HttpStatus.FORBIDDEN, 40302, "无权操作该优惠券模板"),
    TEMPLATE_STATUS_CONFLICT(HttpStatus.CONFLICT, 40901, "当前优惠券模板状态不允许该操作"),
    TEMPLATE_INVALID(HttpStatus.BAD_REQUEST, 40001, "优惠券模板参数不合法"),
    RECEIVE_LIMIT_REACHED(HttpStatus.CONFLICT, 40902, "已达到该优惠券领取上限"),
    OUT_OF_STOCK(HttpStatus.CONFLICT, 40903, "优惠券库存不足"),
    USER_COUPON_NOT_FOUND(HttpStatus.NOT_FOUND, 40402, "用户优惠券不存在"),
    USER_COUPON_FORBIDDEN(HttpStatus.FORBIDDEN, 40303, "无权操作该用户优惠券"),
    USER_COUPON_STATUS_CONFLICT(HttpStatus.CONFLICT, 40904, "当前优惠券状态不允许该操作"),
    CLAIM_REQUEST_NOT_FOUND(HttpStatus.NOT_FOUND, 40403, "领券请求不存在或已过期"),
    COUPON_NOT_APPLICABLE(HttpStatus.BAD_REQUEST, 40002, "当前优惠券不可用于该订单"),
    REMOTE_SERVICE_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, 50001, "远程服务调用失败，请稍后重试"),
    SAVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, 50002, "优惠券数据保存失败，请稍后重试");

    private final HttpStatus httpStatus;
    private final Integer code;
    private final String message;

    CouponErrorCode(HttpStatus httpStatus, Integer code, String message) {
        this.httpStatus = httpStatus;
        this.code = code;
        this.message = message;
    }

    public CouponBizException toException() {
        return new CouponBizException(httpStatus, code, message);
    }

    public CouponBizException toException(String message) {
        return new CouponBizException(httpStatus, code, message);
    }
}
