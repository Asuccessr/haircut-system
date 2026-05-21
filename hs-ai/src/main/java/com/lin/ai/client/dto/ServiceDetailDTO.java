package com.lin.ai.client.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ServiceDetailDTO {

    private Long serviceId;
    private Long merchantId;
    private String merchantName;
    private Long categoryId;
    private String categoryName;
    private String serviceName;
    private String coverUrl;
    private String description;
    private BigDecimal price;
    private Integer duration;
    private Integer supportHomeService;
    private Integer salesCount;
    private List<String> mediaUrls;
    private List<String> tags;
    private String auditStatus;
    private String publishStatus;
}
