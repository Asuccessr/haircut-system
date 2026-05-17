package com.lin.hsreview.client.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TradeOrderDTO {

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
