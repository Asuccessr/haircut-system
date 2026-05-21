package com.lin.ai.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiAppointmentDraftViewVO {

    private Long serviceId;
    private LocalDate appointmentDate;
    private LocalTime startTime;
    private Integer isHomeService;
    private Long addressId;
    private String addressSnapshot;
    private String contactName;
    private String contactPhone;
    private String userRemark;
    private Boolean ready;
    private List<String> missingFields;
    private LocalDateTime updatedAt;
}
