package com.lin.hsappointment.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@Builder
public class ScheduleRuleVO {

    private Long id;
    private Long merchantId;
    private Integer weekday;
    private LocalTime startTime;
    private LocalTime endTime;
    private Integer unitMinutes;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
