package com.lin.hscatalog.client;

import com.lin.hscatalog.client.dto.MerchantSimpleDTO;
import com.lin.hscatalog.client.fallback.InternalMerchantClientFallbackFactory;
import com.lin.hscatalog.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@FeignClient(
        contextId = "catalogInternalMerchantClient",
        name = "hs-user",
        path = "/internal/merchants",
        fallbackFactory = InternalMerchantClientFallbackFactory.class
)
public interface InternalMerchantClient {

    @PostMapping("/simple")
    ApiResponse<List<MerchantSimpleDTO>> listMerchantSimple(@RequestBody List<Long> merchantIds);
}
