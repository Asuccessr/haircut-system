package com.lin.coupon.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class CouponTemplateListItemVO {

    private Long id;
    private Long merchantId;
    private String title;
    private Integer couponType;
    private BigDecimal thresholdAmount;
    private BigDecimal discountAmount;
    private BigDecimal discountRate;
    private Integer totalStock;
    private Integer issuedStock;
    private Integer usedStock;
    private Integer remainingStock;
    private Integer receiveLimitPerUser;
    private String issueMode;
    private Integer validType;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer validDays;
    private LocalDateTime issueStartTime;
    private LocalDateTime issueEndTime;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
