package com.lin.hscatalog.client;

import com.lin.hscatalog.client.fallback.UserClientFallbackFactory;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(
        name = "hs-user",
        path = "/user",
        fallbackFactory = UserClientFallbackFactory.class
)
public interface UserClient {

    // 服务间直连不使用网关 /api 前缀。
    @GetMapping("/MerchantId")
    Long getMerchant();
}
