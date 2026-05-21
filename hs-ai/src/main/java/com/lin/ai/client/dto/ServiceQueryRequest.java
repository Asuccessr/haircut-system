package com.lin.ai.client.dto;

import lombok.Data;

@Data
public class ServiceQueryRequest {

    private Integer pageNum = 1;
    private Integer pageSize = 5;
    private String keyword;
    private Long categoryId;
    private Long merchantId;
    private Integer supportHomeService;
    private String sort;
}
