package com.lin.ai.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentListToolInput {

    private Integer pageNum = 1;
    private Integer pageSize = 5;
    private String status;
    private Long serviceId;
    private LocalDate startDate;
    private LocalDate endDate;
}
