package com.lin.coupon.domain.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class CouponTemplateQueryDTO {

    private String title;

    private Integer status;

    private Long merchantId;

    @Min(value = 1, message = "页码至少为1")
    private Integer pageNum = 1;

    @Min(value = 1, message = "每页数量至少为1")
    @Max(value = 100, message = "每页数量不能超过100")
    private Integer pageSize = 10;
}
