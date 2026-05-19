package com.lin.coupon.domain.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CouponTemplateCreateDTO {

    private Long merchantId;

    @NotBlank(message = "优惠券标题不能为空")
    @Size(max = 100, message = "优惠券标题不能超过100个字符")
    private String title;

    @NotNull(message = "优惠券类型不能为空")
    private Integer couponType;

    @DecimalMin(value = "0.00", inclusive = false, message = "使用门槛金额必须大于0")
    private BigDecimal thresholdAmount;

    @DecimalMin(value = "0.00", inclusive = false, message = "减免金额必须大于0")
    private BigDecimal discountAmount;

    @DecimalMin(value = "0.10", inclusive = true, message = "折扣率不能小于0.10")
    private BigDecimal discountRate;

    @NotNull(message = "总库存不能为空")
    private Integer totalStock;

    @Min(value = 1, message = "每人限领数量至少为1")
    private Integer receiveLimitPerUser;

    /**
     * 发放模式为空时默认按 NORMAL 处理，兼容旧请求。
     */
    private String issueMode;

    @NotNull(message = "有效期类型不能为空")
    private Integer validType;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    @Min(value = 1, message = "有效天数至少为1")
    private Integer validDays;

    private LocalDateTime issueStartTime;

    private LocalDateTime issueEndTime;
}
