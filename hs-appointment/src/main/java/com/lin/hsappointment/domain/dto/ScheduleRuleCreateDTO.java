package com.lin.hsappointment.domain.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalTime;

@Data
public class ScheduleRuleCreateDTO {

    @NotNull(message = "星期不能为空")
    @Min(value = 1, message = "星期范围是1-7")
    @Max(value = 7, message = "星期范围是1-7")
    private Integer weekday;

    @NotNull(message = "开始时间不能为空")
    private LocalTime startTime;

    @NotNull(message = "结束时间不能为空")
    private LocalTime endTime;

    @NotNull(message = "时间粒度不能为空")
    @Min(value = 5, message = "时间粒度不能小于5分钟")
    @Max(value = 240, message = "时间粒度不能超过240分钟")
    private Integer unitMinutes = 30;

    private Integer status = 1;
}
