package com.lin.ai.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubmitAppointmentDraftToolInput {

    private Long serviceId;
    private LocalDate appointmentDate;
    private LocalTime startTime;
    private Integer isHomeService;
    private Long addressId;
    private String addressSnapshot;
    private String contactName;
    private String contactPhone;
    private String userRemark;
}
