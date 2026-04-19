package com.lin.hscatalog.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 管理端服务审核列表项
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminCatalogServiceListItemVO {

    private Long serviceId;

    private Long merchantId;

    private Long categoryId;

    private String categoryName;

    private String serviceName;

    private String coverUrl;

    private BigDecimal price;

    private Integer duration;

    private Integer supportHomeService;

    private String auditStatus;

    private String publishStatus;

    private Integer salesCount;

    private String auditRemark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
