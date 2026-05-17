package com.lin.hstrade.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class MerchantOrderListItemVO {

    private Long orderId;
    private String orderNo;
    private Long userId;
    private Long appointmentId;
    private BigDecimal payableAmount;
    private BigDecimal paidAmount;
    private String status;
    private LocalDate appointmentDate;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
