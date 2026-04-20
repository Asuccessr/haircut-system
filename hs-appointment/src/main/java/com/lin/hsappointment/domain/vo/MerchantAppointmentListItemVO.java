package com.lin.hsappointment.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class MerchantAppointmentListItemVO {

    private Long appointmentId;
    private String appointmentNo;
    private Long userId;
    private Long serviceId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer duration;
    private Integer isHomeService;
    private String contactName;
    private String contactPhone;
    private String userRemark;
    private String merchantRemark;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
