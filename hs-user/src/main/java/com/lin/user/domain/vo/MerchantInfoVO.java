package com.lin.user.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 商户资料返回对象
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantInfoVO {

    private Long id;

    private Long userId;

    private String shopName;

    private String shopLogo;

    private String contactName;

    private String contactPhone;

    private String shopAddress;

    private String businessHours;

    private String description;

    private String reviewStatus;

    private Integer merchantStatus;

    private Boolean allowPlatformCoupons;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
