package com.lin.ai.client.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class AppointmentDetailDTO {

    private Long appointmentId;
    private String appointmentNo;
    private Long userId;
    private Long merchantId;
    private Long serviceId;
    private LocalDate appointmentDate;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer duration;
    private Integer isHomeService;
    private Long addressId;
    private String addressSnapshot;
    private String contactName;
    private String contactPhone;
    private String userRemark;
    private String merchantRemark;
    private String status;
    private String source;
    private String cancelledBy;
    private String cancelledReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
