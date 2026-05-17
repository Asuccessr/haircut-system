package com.lin.hstrade.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class OrderPreviewVO {

    private Long appointmentId;
    private Long serviceId;
    private Long merchantId;
    private String serviceName;
    private String coverUrl;
    private Long categoryId;
    private BigDecimal price;
    private Integer duration;
    private Integer supportHomeService;
    private LocalDate appointmentDate;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal payableAmount;
}
