package com.lin.hsappointment.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AppointmentSlotVO {

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private Boolean available;
}
