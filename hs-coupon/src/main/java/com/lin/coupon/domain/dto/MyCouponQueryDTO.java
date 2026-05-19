package com.lin.coupon.domain.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class MyCouponQueryDTO {

    @Min(value = 0, message = "状态值不合法")
    @Max(value = 2, message = "状态值不合法")
    private Integer status;

    @Min(value = 1, message = "商家ID至少为1")
    private Long merchantId;

    @Min(value = 1, message = "页码至少为1")
    private Integer pageNum = 1;

    @Min(value = 1, message = "每页数量至少为1")
    @Max(value = 100, message = "每页数量不能超过100")
    private Integer pageSize = 10;
}
