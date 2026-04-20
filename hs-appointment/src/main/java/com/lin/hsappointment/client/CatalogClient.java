package com.lin.hsappointment.client;

import com.lin.hsappointment.client.dto.CatalogServiceDTO;
import com.lin.hsappointment.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "hs-catalog", path = "/internal/catalog")
public interface CatalogClient {

    @GetMapping("/services/{serviceId}")
    ApiResponse<CatalogServiceDTO> getAppointmentService(@PathVariable("serviceId") Long serviceId);
}
