package com.lin.hstrade.domain.dto.internal;

import lombok.Data;

/**
 * 延迟关单消息体。
 */
@Data
public class TradeOrderCloseCommand {

    private Long orderId;
}
