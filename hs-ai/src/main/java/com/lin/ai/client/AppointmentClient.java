package com.lin.ai.client;

import com.lin.ai.client.dto.AppointmentCreateCommand;
import com.lin.ai.client.dto.AppointmentDetailDTO;
import com.lin.ai.client.dto.AppointmentListItemDTO;
import com.lin.ai.client.dto.AppointmentListQueryRequest;
import com.lin.ai.client.dto.AppointmentSlotDTO;
import com.lin.ai.client.dto.AppointmentSlotQueryRequest;
import com.lin.ai.client.dto.PageResult;
import com.lin.ai.config.FeignRequestConfig;
import com.lin.common.utils.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.cloud.openfeign.SpringQueryMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@FeignClient(name = "hs-appointment", configuration = FeignRequestConfig.class)
public interface AppointmentClient {

    @GetMapping("/appointments/slots")
    ApiResponse<List<AppointmentSlotDTO>> getAvailableSlots(@SpringQueryMap AppointmentSlotQueryRequest request);

    @PostMapping("/appointments")
    ApiResponse<AppointmentDetailDTO> createAppointment(@RequestBody AppointmentCreateCommand request);

    @GetMapping("/appointments/my")
    ApiResponse<PageResult<AppointmentListItemDTO>> listMyAppointments(@SpringQueryMap AppointmentListQueryRequest request);

    @GetMapping("/appointments/{appointmentId}")
    ApiResponse<AppointmentDetailDTO> getAppointmentDetail(@PathVariable("appointmentId") Long appointmentId);
}
