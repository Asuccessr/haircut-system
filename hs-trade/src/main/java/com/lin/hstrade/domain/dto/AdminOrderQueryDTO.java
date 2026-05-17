package com.lin.hstrade.domain.dto;

import lombok.Data;

@Data
public class AdminOrderQueryDTO {

    private Integer pageNum = 1;

    private Integer pageSize = 10;

    private Long userId;

    private Long merchantId;

    private String status;

    private String orderNo;
}
