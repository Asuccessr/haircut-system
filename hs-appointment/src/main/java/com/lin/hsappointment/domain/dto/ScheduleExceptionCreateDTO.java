package com.lin.hsappointment.domain.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class ScheduleExceptionCreateDTO {

    @NotNull(message = "特殊日期不能为空")
    @FutureOrPresent(message = "特殊日期不能早于今天")
    private LocalDate scheduleDate;

    @NotBlank(message = "例外类型不能为空")
    private String exceptionType;

    private LocalTime startTime;

    private LocalTime endTime;

    @Size(max = 255, message = "备注不能超过255个字符")
    private String remark;
}
