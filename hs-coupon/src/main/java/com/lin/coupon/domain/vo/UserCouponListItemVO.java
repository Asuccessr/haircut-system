package com.lin.coupon.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class UserCouponListItemVO {

    private Long userCouponId;
    private Long templateId;
    private Long merchantId;
    private String title;
    private Integer couponType;
    private BigDecimal thresholdAmount;
    private BigDecimal discountAmount;
    private BigDecimal discountRate;
    private LocalDateTime validStartTime;
    private LocalDateTime validEndTime;
    private Integer status;
    private Integer displayStatus;
    private String orderNo;
    private LocalDateTime lockedAt;
    private LocalDateTime usedAt;
    private LocalDateTime expiredAt;
    private String source;
    private LocalDateTime createdAt;
}
