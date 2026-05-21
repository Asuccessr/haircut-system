package com.lin.ai.client.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ServiceListItemDTO {

    private Long serviceId;
    private Long merchantId;
    private String merchantName;
    private Long categoryId;
    private String serviceName;
    private String coverUrl;
    private BigDecimal price;
    private Integer duration;
    private Integer supportHomeService;
    private Integer salesCount;
    private List<String> tags;
}
