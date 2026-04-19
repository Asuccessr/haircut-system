package com.lin.hscatalog.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 服务分类返回对象
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceCategoryVO {

    private Long id;

    private String name;

    private String icon;

    private Integer sort;
}