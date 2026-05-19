package com.lin.hstrade.domain.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class OrderCreateVO {

    private Boolean accepted;
    private Long orderId;
    private String orderNo;
    private String status;
    private String requestId;
    private String requestStatus;
    private String message;
}
