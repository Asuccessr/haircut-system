package com.lin.hsreview.client;

import com.lin.hsreview.client.dto.UserCurrentInfoDTO;
import com.lin.hsreview.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(contextId = "reviewUserClient", name = "hs-user", path = "/user")
public interface UserClient {

    @GetMapping("/info")
    ApiResponse<UserCurrentInfoDTO> getCurrentUserInfo();

    @GetMapping("/MerchantId")
    Long getMerchantId();
}
