package com.lin.ai.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiAppointmentDraftState {

    private Long serviceId;
    private LocalDate appointmentDate;
    private LocalTime startTime;
    private Integer isHomeService = 0;
    private Long addressId;
    private String addressSnapshot;
    private String contactName;
    private String contactPhone;
    private String userRemark;
    private LocalDateTime updatedAt;
}
