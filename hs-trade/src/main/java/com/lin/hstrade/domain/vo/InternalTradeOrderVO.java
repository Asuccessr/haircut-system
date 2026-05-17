package com.lin.hstrade.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class InternalTradeOrderVO {

    private Long orderId;
    private String orderNo;
    private Long userId;
    private Long merchantId;
    private Long serviceId;
    private String status;
    private LocalDateTime completedTime;
    private String serviceName;
    private String coverUrl;
}
