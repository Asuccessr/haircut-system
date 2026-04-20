package com.lin.hsappointment.client;

import com.lin.hsappointment.client.dto.UserCurrentInfoDTO;
import com.lin.hsappointment.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "hs-user", path = "/user")
public interface UserClient {

    @GetMapping("/info")
    ApiResponse<UserCurrentInfoDTO> getCurrentUserInfo();

    @GetMapping("/MerchantId")
    Long getMerchantId();
}
