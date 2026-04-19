package com.lin.hscatalog.domain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 管理端服务审核列表查询参数
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminCatalogServiceQueryDTO {

    @Min(value = 1, message = "页码不能小于1")
    @Builder.Default
    private Integer pageNum = 1;

    @Min(value = 1, message = "每页数量不能小于1")
    @Builder.Default
    private Integer pageSize = 10;

    private String keyword;

    private String auditStatus;

    private String publishStatus;

    @Positive(message = "商户ID必须大于0")
    private Long merchantId;
}
