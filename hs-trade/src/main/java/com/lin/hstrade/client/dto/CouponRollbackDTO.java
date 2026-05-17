package com.lin.hstrade.client.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CouponRollbackDTO {

    private String orderNo;
    private String reason;
}
