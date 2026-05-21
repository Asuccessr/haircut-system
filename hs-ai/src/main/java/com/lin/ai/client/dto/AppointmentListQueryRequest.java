package com.lin.ai.client.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class AppointmentListQueryRequest {

    private Integer pageNum = 1;
    private Integer pageSize = 5;
    private String status;
    private Long serviceId;
    private LocalDate startDate;
    private LocalDate endDate;
}
