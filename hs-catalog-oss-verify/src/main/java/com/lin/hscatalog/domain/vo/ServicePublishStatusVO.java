package com.lin.hscatalog.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 服务发布状态返回对象
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServicePublishStatusVO {

    private Long serviceId;

    /**
     * 审核状态：PENDING / APPROVED / REJECTED
     */
    private String auditStatus;

    /**
     * 发布状态：DRAFT / PUBLISHED / UNPUBLISHED
     */
    private String publishStatus;

    /**
     * 是否允许上架
     */
    private Boolean canPublish;

    /**
     * 是否允许下架
     */
    private Boolean canUnpublish;
}