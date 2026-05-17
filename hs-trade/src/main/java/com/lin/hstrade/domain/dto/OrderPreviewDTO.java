package com.lin.hstrade.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderPreviewDTO {

    @NotNull(message = "预约ID不能为空")
    private Long appointmentId;

    private Long couponId;
}
