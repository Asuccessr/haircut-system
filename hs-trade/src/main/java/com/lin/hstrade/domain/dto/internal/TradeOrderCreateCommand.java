package com.lin.hstrade.domain.dto.internal;

import lombok.Data;

/**
 * 秒杀优惠券建单消息体。
 */
@Data
public class TradeOrderCreateCommand {

    private String requestId;
    private Long userId;
    private Long appointmentId;
    private Long couponId;
    private String userRemark;
}
