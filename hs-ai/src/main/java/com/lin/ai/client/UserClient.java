package com.lin.ai.client;

import com.lin.ai.client.dto.UserCurrentInfoDTO;
import com.lin.ai.config.FeignRequestConfig;
import com.lin.common.utils.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "hs-user", configuration = FeignRequestConfig.class)
public interface UserClient {

    @GetMapping("/user/info")
    ApiResponse<UserCurrentInfoDTO> getCurrentUserInfo();
}
