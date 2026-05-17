package com.lin.hstrade.util;

import cn.hutool.core.util.IdUtil;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 交易单号生成器
 * 负责订单号、支付流水号、退款单号的唯一性生成
 */
@Component
public class TradeNoGenerator {

    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    /**
     * 生成订单号：ORD + 时间戳(17位) + UUID前8位
     * 示例：ORD20260516143025123A1B2C3D4
     */
    public String generateOrderNo() {
        return "ORD" + LocalDateTime.now().format(TIMESTAMP_FORMATTER)
                + IdUtil.fastSimpleUUID().substring(0, 8).toUpperCase();
    }

    /**
     * 生成支付流水号：PAY + 时间戳 + UUID前8位
     */
    public String generatePayNo() {
        return "PAY" + LocalDateTime.now().format(TIMESTAMP_FORMATTER)
                + IdUtil.fastSimpleUUID().substring(0, 8).toUpperCase();
    }

    /**
     * 生成退款单号：RF + 时间戳 + UUID前8位
     */
    public String generateRefundNo() {
        return "RF" + LocalDateTime.now().format(TIMESTAMP_FORMATTER)
                + IdUtil.fastSimpleUUID().substring(0, 8).toUpperCase();
    }
}
