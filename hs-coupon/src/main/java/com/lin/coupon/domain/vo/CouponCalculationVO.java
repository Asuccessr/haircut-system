package com.lin.coupon.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class CouponCalculationVO {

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
