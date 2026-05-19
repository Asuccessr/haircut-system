package com.lin.hsappointment.client;

import com.lin.hsappointment.client.dto.TradeAppointmentOrderDTO;
import com.lin.hsappointment.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Map;

@FeignClient(name = "hs-trade", path = "/internal/trade")
public interface TradeClient {

    @PostMapping("/orders/by-appointments")
    ApiResponse<Map<Long, TradeAppointmentOrderDTO>> listOrdersByAppointmentIds(@RequestBody List<Long> appointmentIds);
}
