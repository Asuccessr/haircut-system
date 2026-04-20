package com.lin.hsappointment.domain.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Data
public class AdminAppointmentQueryDTO {

    private Integer pageNum = 1;

    private Integer pageSize = 10;

    private Long userId;

    private Long merchantId;

    private Long serviceId;

    private String status;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;
}
