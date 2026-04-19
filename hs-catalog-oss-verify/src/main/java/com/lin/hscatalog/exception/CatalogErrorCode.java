package com.lin.hscatalog.exception;

import org.springframework.http.HttpStatus;

public enum CatalogErrorCode {
    MERCHANT_IDENTITY_REQUIRED(HttpStatus.UNAUTHORIZED, 40101, "获取商户身份失败，请重新登录后重试"),
    CATEGORY_NOT_FOUND(HttpStatus.NOT_FOUND, 40401, "服务分类不存在"),
    SERVICE_NOT_FOUND(HttpStatus.NOT_FOUND, 40402, "服务不存在"),
    SERVICE_NOT_VISIBLE(HttpStatus.NOT_FOUND, 40403, "服务不可见"),
    SERVICE_FORBIDDEN(HttpStatus.FORBIDDEN, 40301, "无权操作其他商户的服务"),
    SERVICE_PUBLISH_FALSE(HttpStatus.FORBIDDEN, 40302, "服务未通过审核，无法上架"),
    SERVICE_SAVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, 50001, "保存服务失败，请稍后重试"),
    SERVICE_DELETE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, 50002, "删除服务失败，请稍后重试");

    private final HttpStatus httpStatus;
    private final Integer code;
    private final String message;

    CatalogErrorCode(HttpStatus httpStatus, Integer code, String message) {
        this.httpStatus = httpStatus;
        this.code = code;
        this.message = message;
    }

    public CatalogBizException toException() {
        return new CatalogBizException(httpStatus, code, message);
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public Integer getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
