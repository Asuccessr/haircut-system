package com.lin.hsappointment.domain.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AppointmentRejectDTO {

    @Size(max = 255, message = "商家备注不能超过255个字符")
    private String remark;
}
