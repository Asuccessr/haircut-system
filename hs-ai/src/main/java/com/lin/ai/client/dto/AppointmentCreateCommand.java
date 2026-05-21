package com.lin.ai.client.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class AppointmentCreateCommand {

    private Long serviceId;
    private LocalDate appointmentDate;
    private LocalTime startTime;
    private Integer isHomeService = 0;
    private Long addressId;
    private String addressSnapshot;
    private String contactName;
    private String contactPhone;
    private String userRemark;
}
