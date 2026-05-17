package com.lin.hscatalog.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class InternalCatalogServiceVO {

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
