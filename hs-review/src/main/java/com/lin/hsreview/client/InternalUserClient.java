package com.lin.hsreview.client;

import com.lin.hsreview.client.dto.UserSimpleDTO;
import com.lin.hsreview.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(contextId = "reviewInternalUserClient", name = "hs-user", path = "/internal/users")
public interface InternalUserClient {

    @GetMapping("/{userId}/simple")
    ApiResponse<UserSimpleDTO> getUserSimple(@PathVariable("userId") Long userId);
}
