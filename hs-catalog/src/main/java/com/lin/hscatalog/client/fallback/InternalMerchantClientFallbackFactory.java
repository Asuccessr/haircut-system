package com.lin.hscatalog.client.fallback;

import com.lin.hscatalog.client.InternalMerchantClient;
import com.lin.hscatalog.client.dto.MerchantSimpleDTO;
import com.lin.hscatalog.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Slf4j
@Component
public class InternalMerchantClientFallbackFactory implements FallbackFactory<InternalMerchantClient> {

    @Override
    public InternalMerchantClient create(Throwable cause) {
        log.error("调用 hs-user 商家内部服务失败，触发降级", cause);
        return merchantIds -> {
            log.warn("批量获取商家名称失败，返回空列表");
            return ApiResponse.success("fallback", Collections.<MerchantSimpleDTO>emptyList());
        };
    }
}
