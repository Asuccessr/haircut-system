package com.lin.hstrade.client;

import com.lin.hstrade.client.dto.CatalogServiceDTO;
import com.lin.hstrade.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "hs-catalog", path = "/internal/catalog")
public interface CatalogClient {

    @GetMapping("/services/{serviceId}")
    ApiResponse<CatalogServiceDTO> getServiceDetail(@PathVariable("serviceId") Long serviceId);
}
