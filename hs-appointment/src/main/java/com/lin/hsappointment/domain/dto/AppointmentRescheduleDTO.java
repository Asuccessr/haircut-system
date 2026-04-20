package com.lin.hsappointment.domain.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class AppointmentRescheduleDTO {

    @NotNull(message = "预约日期不能为空")
    @FutureOrPresent(message = "预约日期不能早于今天")
    private LocalDate appointmentDate;

    @NotNull(message = "开始时间不能为空")
    private LocalTime startTime;

    @Size(max = 255, message = "改约原因不能超过255个字符")
    private String reason;
}
