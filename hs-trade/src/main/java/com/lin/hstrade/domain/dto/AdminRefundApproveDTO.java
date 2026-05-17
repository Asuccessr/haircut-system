package com.lin.hstrade.domain.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AdminRefundApproveDTO {

    @Size(max = 255, message = "审核备注不能超过255个字符")
    private String remark;
}
