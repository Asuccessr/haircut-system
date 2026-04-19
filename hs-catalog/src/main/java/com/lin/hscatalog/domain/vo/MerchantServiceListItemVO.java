package com.lin.hscatalog.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 商家服务列表项返回对象
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantServiceListItemVO {

    private Long serviceId;

    private Long categoryId;

    private String categoryName;

    private String serviceName;

    private String coverUrl;

    private List<String> mediaUrls;

    private BigDecimal price;

    private Integer duration;

    /**
     * 是否支持上门：0否 1是
     */
    private Integer supportHomeService;

    private String auditStatus;

    private String publishStatus;

    private Integer salesCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
