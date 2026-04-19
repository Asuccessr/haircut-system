package com.lin.hscatalog.client.fallback;

import com.lin.hscatalog.client.UserClient;
import com.lin.hscatalog.client.dto.UserCurrentInfoDTO;
import com.lin.hscatalog.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class UserClientFallbackFactory implements FallbackFactory<UserClient> {

    @Override
    public UserClient create(Throwable cause) {
        log.error("调用 hs-user 服务失败，触发降级", cause);

        return new UserClient() {
            @Override
            public Long getMerchant() {
                // 降级时统一返回 null，由业务层转换成可读错误。
                log.warn("获取商户ID失败，返回空结果");
                return null;
            }

            @Override
            public ApiResponse<UserCurrentInfoDTO> getCurrentUserInfo() {
                log.warn("获取当前用户信息失败，返回空结果");
                return null;
            }
        };
    }
}