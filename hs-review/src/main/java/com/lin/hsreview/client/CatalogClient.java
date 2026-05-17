package com.lin.hsreview.client;

import com.lin.hsreview.client.dto.CatalogServiceDTO;
import com.lin.hsreview.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "hs-catalog", path = "/internal/catalog")
public interface CatalogClient {

    @GetMapping("/services/{serviceId}")
    ApiResponse<CatalogServiceDTO> getServiceDetail(@PathVariable("serviceId") Long serviceId);
}
