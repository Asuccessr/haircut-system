package com.lin.coupon.client;

import com.lin.coupon.client.dto.UserCurrentInfoDTO;
import com.lin.coupon.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(contextId = "couponUserClient", name = "hs-user", path = "/user")
public interface UserClient {

    @GetMapping("/info")
    ApiResponse<UserCurrentInfoDTO> getCurrentUserInfo();

    @GetMapping("/MerchantId")
    Long getMerchantId();
}
