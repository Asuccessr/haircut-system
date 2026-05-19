package com.lin.hstrade.client.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CouponCalculationDTO {

    private Long userCouponId;
    private Long templateId;
    private String title;
    private BigDecimal thresholdAmount;
    private BigDecimal discountAmount;
    private BigDecimal actualPayAmount;
    private String issueMode;
    private LocalDateTime validStartTime;
    private LocalDateTime validEndTime;
}
