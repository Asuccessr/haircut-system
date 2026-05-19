package com.lin.hscatalog.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 服务详情返回对象
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceDetailVO {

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

    /**
     * 是否支持上门：0否 1是
     */
    private Integer supportHomeService;

    private Integer salesCount;

    /**
     * 服务图片
     */
    private List<String> mediaUrls;

    /**
     * 标签列表
     */
    private List<String> tags;

    /**
     * 状态字段，用户端一般不一定返回，但这里先预留
     */
    private String auditStatus;

    private String publishStatus;
}
