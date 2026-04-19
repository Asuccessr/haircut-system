package com.lin.hscatalog.domain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 服务列表查询入参
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceQueryDTO {

    /**
     * 页码
     */
    @Min(value = 1, message = "页码不能小于1")
    @Builder.Default
    private Integer pageNum = 1;

    /**
     * 每页大小
     */
    @Min(value = 1, message = "每页数量不能小于1")
    @Builder.Default
    private Integer pageSize = 10;

    /**
     * 关键字
     */
    private String keyword;

    /**
     * 分类ID
     */
    @Positive(message = "分类ID必须大于0")
    private Long categoryId;

    /**
     * 商家ID
     */
    @Positive(message = "商家ID必须大于0")
    private Long merchantId;

    /**
     * 是否支持上门，0否1是
     */
    private Integer supportHomeService;

    /**
     * 排序规则：popular / price_asc / price_desc
     */
    private String sort;
}
