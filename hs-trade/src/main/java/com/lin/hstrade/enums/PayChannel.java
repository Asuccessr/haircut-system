package com.lin.hstrade.enums;

import java.util.Arrays;

/**
 * 支付渠道，第一版只实际支持 MOCK。
 */
public enum PayChannel {
    MOCK,
    WECHAT,
    ALIPAY;

    public static PayChannel of(String value) {
        return Arrays.stream(values())
                .filter(item -> item.name().equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("不支持的支付渠道：" + value));
    }
}
