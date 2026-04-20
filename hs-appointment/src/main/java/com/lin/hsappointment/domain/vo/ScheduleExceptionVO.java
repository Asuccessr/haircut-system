package com.lin.hsappointment.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@Builder
public class ScheduleExceptionVO {

    private Long id;
    private Long merchantId;
    private LocalDate scheduleDate;
    private String exceptionType;
    private LocalTime startTime;
    private LocalTime endTime;
    private String remark;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
