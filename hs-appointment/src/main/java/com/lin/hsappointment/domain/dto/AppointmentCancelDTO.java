package com.lin.hsappointment.domain.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AppointmentCancelDTO {

    @Size(max = 255, message = "取消原因不能超过255个字符")
    private String reason;
}
