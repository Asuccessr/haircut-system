package com.lin.hsreview.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ReviewErrorCode {

    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, 401, "请先登录"),
    FORBIDDEN(HttpStatus.FORBIDDEN, 403, "无权操作该评价"),
    ADMIN_FORBIDDEN(HttpStatus.FORBIDDEN, 40301, "当前账号不是管理员"),
    MERCHANT_REQUIRED(HttpStatus.FORBIDDEN, 40302, "当前账号不是商户"),
    ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, 40402, "订单不存在"),
    ORDER_NOT_REVIEWABLE(HttpStatus.CONFLICT, 40901, "订单未完成，暂不能评价"),
    REVIEW_ALREADY_EXISTS(HttpStatus.CONFLICT, 40902, "该订单已评价，请勿重复提交"),
    REVIEW_NOT_FOUND(HttpStatus.NOT_FOUND, 40401, "评价不存在"),
    REVIEW_HIDDEN(HttpStatus.CONFLICT, 40903, "评价已隐藏，暂不能回复"),
    REVIEW_REPLY_EXISTS(HttpStatus.CONFLICT, 40904, "该评价已回复"),
    SCORE_INVALID(HttpStatus.BAD_REQUEST, 40001, "评分必须在1到5之间"),
    MEDIA_TOO_MANY(HttpStatus.BAD_REQUEST, 40002, "评价图片最多上传9张"),
    STATUS_INVALID(HttpStatus.BAD_REQUEST, 40003, "评价状态不合法"),
    REMOTE_SERVICE_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, 50001, "远程服务调用失败，请稍后重试"),
    SAVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, 50002, "评价保存失败，请稍后重试");

    private final HttpStatus httpStatus;
    private final Integer code;
    private final String message;

    ReviewErrorCode(HttpStatus httpStatus, Integer code, String message) {
        this.httpStatus = httpStatus;
        this.code = code;
        this.message = message;
    }

    public ReviewBizException toException() {
        return new ReviewBizException(httpStatus, code, message);
    }
}
