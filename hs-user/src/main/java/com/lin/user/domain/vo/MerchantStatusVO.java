package com.lin.user.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商家状态返回对象
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantStatusVO {

    /**
     * 是否已入驻
     */
    private Boolean applied;

    /**
     * 商家ID
     */
    private Long merchantId;

    /**
     * 店铺名称
     */
    private String shopName;

    /**
     * 审核状态：PENDING / APPROVED / REJECTED
     */
    private String reviewStatus;

    /**
     * 商家状态：1正常 0停用
     */
    private Integer merchantStatus;

    /**
     * 是否可以进入商家后台
     */
    private Boolean canAccessMerchantConsole;
}