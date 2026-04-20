package com.lin.hsappointment.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AppointmentListItemVO {

    private Long appointmentId;
    private String appointmentNo;
    private Long merchantId;
    private Long serviceId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer duration;
    private Integer isHomeService;
    private String status;
    private String userRemark;
    private String merchantRemark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
