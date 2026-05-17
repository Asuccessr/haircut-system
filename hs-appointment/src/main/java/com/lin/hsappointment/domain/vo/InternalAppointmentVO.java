package com.lin.hsappointment.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class InternalAppointmentVO {

    private Long appointmentId;

    private Long userId;

    private Long merchantId;

    private Long serviceId;

    private String status;

    private LocalDate appointmentDate;

    private LocalDateTime startTime;

    private LocalDateTime endTime;
}
