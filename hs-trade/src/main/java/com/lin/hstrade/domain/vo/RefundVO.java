package com.lin.hstrade.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class RefundVO {

    private String refundNo;
    private BigDecimal refundAmount;
    private String refundStatus;
}
