package com.lin.hstrade.client;

import com.lin.hstrade.client.dto.AppointmentDTO;
import com.lin.hstrade.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "hs-appointment", path = "/internal/appointments")
public interface AppointmentClient {

    @GetMapping("/{appointmentId}")
    ApiResponse<AppointmentDTO> getAppointment(@PathVariable("appointmentId") Long appointmentId);
}
