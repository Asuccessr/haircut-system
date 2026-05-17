package com.lin.hstrade.client.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class AppointmentDTO {

    private Long appointmentId;
    private Long userId;
    private Long merchantId;
    private Long serviceId;
    private String status;
    private LocalDate appointmentDate;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
