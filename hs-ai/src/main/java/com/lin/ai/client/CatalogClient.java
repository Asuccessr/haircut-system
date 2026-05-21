package com.lin.ai.client;

import com.lin.ai.client.dto.PageResult;
import com.lin.ai.client.dto.ServiceCategoryDTO;
import com.lin.ai.client.dto.ServiceDetailDTO;
import com.lin.ai.client.dto.ServiceListItemDTO;
import com.lin.ai.client.dto.ServiceQueryRequest;
import com.lin.ai.config.FeignRequestConfig;
import com.lin.common.utils.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.cloud.openfeign.SpringQueryMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "hs-catalog", configuration = FeignRequestConfig.class)
public interface CatalogClient {

    @GetMapping("/catalog/categories")
    ApiResponse<List<ServiceCategoryDTO>> listServiceCategories();

    @GetMapping("/catalog/services")
    ApiResponse<PageResult<ServiceListItemDTO>> searchServices(@SpringQueryMap ServiceQueryRequest request);

    @GetMapping("/catalog/services/{serviceId}")
    ApiResponse<ServiceDetailDTO> getServiceDetail(@PathVariable("serviceId") Long serviceId);
}
