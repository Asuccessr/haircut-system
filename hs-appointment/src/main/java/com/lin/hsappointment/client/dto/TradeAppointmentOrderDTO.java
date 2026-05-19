package com.lin.hsappointment.client.dto;

import lombok.Data;

@Data
public class TradeAppointmentOrderDTO {

    private Long orderId;

    private Long appointmentId;

    private String orderNo;

    private String status;
}
