package com.lin.hstrade.client;

import com.lin.hstrade.client.dto.UserCurrentInfoDTO;
import com.lin.hstrade.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "hs-user", path = "/user")
public interface UserClient {

    @GetMapping("/info")
    ApiResponse<UserCurrentInfoDTO> getCurrentUserInfo();

    @GetMapping("/MerchantId")
    Long getMerchantId();
}
