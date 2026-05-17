package com.lin.hstrade.client.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CouponLockDTO {

    private Long userCouponId;
    private String orderNo;
}
