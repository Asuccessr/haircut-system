package com.lin.hscatalog.client;

import com.lin.hscatalog.client.dto.UserCurrentInfoDTO;
import com.lin.hscatalog.client.fallback.UserClientFallbackFactory;
import com.lin.hscatalog.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(
        name = "hs-user",
        path = "/user",
        fallbackFactory = UserClientFallbackFactory.class
)
public interface UserClient {

    @GetMapping("/MerchantId")
    Long getMerchant();

    @GetMapping("/info")
    ApiResponse<UserCurrentInfoDTO> getCurrentUserInfo();
}