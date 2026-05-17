package com.lin.hstrade.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class OrderListItemVO {

    private Long orderId;
    private String orderNo;
    private Long merchantId;
    private Long appointmentId;
    private BigDecimal payableAmount;
    private BigDecimal paidAmount;
    private String status;
    private LocalDateTime payDeadline;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
