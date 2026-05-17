package com.lin.hsreview.client.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CatalogServiceDTO {

    private Long serviceId;
    private Long merchantId;
    private Long categoryId;
    private String serviceName;
    private String coverUrl;
    private BigDecimal price;
    private Integer duration;
    private Integer supportHomeService;
    private String auditStatus;
    private String publishStatus;
}
