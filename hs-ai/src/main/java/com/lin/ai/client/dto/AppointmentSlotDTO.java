package com.lin.ai.client.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AppointmentSlotDTO {

    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Boolean available;
}
