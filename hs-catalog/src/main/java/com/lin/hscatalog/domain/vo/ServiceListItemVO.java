package com.lin.hscatalog.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 服务列表项返回对象
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceListItemVO {

    private Long serviceId;

    private Long merchantId;

    private String merchantName;

    private Long categoryId;

    private String serviceName;

    private String coverUrl;

    private BigDecimal price;

    private Integer duration;

    /**
     * 是否支持上门：0否 1是
     */
    private Integer supportHomeService;

    private Integer salesCount;

    /**
     * 标签列表
     */
    private List<String> tags;
}
