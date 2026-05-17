package com.lin.hstrade.domain.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class OrderCreateDTO {

    @NotNull(message = "预约ID不能为空")
    private Long appointmentId;

    private Long couponId;

    @Size(max = 255, message = "用户备注不能超过255个字符")
    private String userRemark;
}
