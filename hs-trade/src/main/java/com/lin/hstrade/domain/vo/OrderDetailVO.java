package com.lin.hstrade.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class OrderDetailVO {

    private Long orderId;
    private String orderNo;
    private Long userId;
    private Long merchantId;
    private Long appointmentId;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal payableAmount;
    private BigDecimal paidAmount;
    private String status;
    private Long couponId;
    private LocalDateTime payDeadline;
    private String userRemark;
    private String cancelledReason;
    private String cancelledBy;
    private LocalDateTime completedTime;
    private LocalDateTime closedTime;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long serviceId;
    private String serviceName;
    private String coverUrl;
    private Long categoryId;
    private BigDecimal price;
    private Integer duration;
    private Integer quantity;
    private Integer supportHomeService;
    private LocalDate appointmentDate;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
