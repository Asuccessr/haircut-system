package com.lin.hsappointment.client.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CatalogServiceDTO {

    private Long serviceId;
    private Long merchantId;
    private String serviceName;
    private BigDecimal price;
    private Integer duration;
    private Integer supportHomeService;
    private String auditStatus;
    private String publishStatus;
}
