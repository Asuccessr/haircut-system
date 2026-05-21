package com.lin.ai.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AvailableSlotsToolInput {

    private Long serviceId;
    private LocalDate appointmentDate;
}
