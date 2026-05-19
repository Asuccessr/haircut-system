package com.lin.hstrade.domain.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class InternalAppointmentOrderVO {

    private Long orderId;

    private Long appointmentId;

    private String orderNo;

    private String status;
}
