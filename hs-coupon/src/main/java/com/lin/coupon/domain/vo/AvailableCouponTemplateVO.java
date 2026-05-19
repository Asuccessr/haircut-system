package com.lin.coupon.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AvailableCouponTemplateVO {

    private Long templateId;
    private Long merchantId;
    private String title;
    private Integer couponType;
    private BigDecimal thresholdAmount;
    private BigDecimal discountAmount;
    private BigDecimal discountRate;
    private Integer totalStock;
    private Integer remainingStock;
    private Integer receiveLimitPerUser;
    private String issueMode;
    private Integer validType;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer validDays;
    private LocalDateTime issueStartTime;
    private LocalDateTime issueEndTime;
    private Boolean isClaimed;
}
