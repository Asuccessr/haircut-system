package com.lin.hstrade.client.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CouponSelectedCalculateDTO {

    private Long userId;
    private Long merchantId;
    private Long userCouponId;
    private BigDecimal totalOrderAmount;
}
