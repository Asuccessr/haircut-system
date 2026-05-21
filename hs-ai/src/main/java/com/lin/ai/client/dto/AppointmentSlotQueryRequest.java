package com.lin.ai.client.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class AppointmentSlotQueryRequest {

    private Long serviceId;
    private LocalDate appointmentDate;
}
