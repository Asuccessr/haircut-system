package com.lin.coupon.domain.dto.internal;

import lombok.Data;

/**
 * 秒杀领券消息体。
 * 消费端会根据 requestId 回填异步处理结果。
 */
@Data
public class CouponSeckillClaimCommand {

    private String requestId;
    private Long userId;
    private Long templateId;
}
