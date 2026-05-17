package com.lin.hstrade.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class PayVO {

    private String payNo;
    private BigDecimal payAmount;
    private String payChannel;
    private String payStatus;
    private String mockPayUrl;
}
