package com.lin.coupon.service;

import com.lin.coupon.client.UserClient;
import com.lin.coupon.client.dto.UserCurrentInfoDTO;
import com.lin.coupon.exception.CouponErrorCode;
import com.lin.coupon.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;


/**
 * 拦截非管理员用户，确保只有具备 ADMIN 角色的用户才能执行敏感操作。
 */

@Service
@Slf4j
@RequiredArgsConstructor
public class CouponAuthService {

    private static final String ROLE_ADMIN = "ADMIN";

    private final UserClient userClient;

    public UserCurrentInfoDTO requireCurrentUser() {
        //获取用户信息
        ApiResponse<UserCurrentInfoDTO> response = userClient.getCurrentUserInfo();
        if (response == null || response.getData() == null || response.getData().getId() == null) {
            throw CouponErrorCode.UNAUTHORIZED.toException();
        }
        return response.getData();
    }

    public Long requireCurrentUserId() {
        return requireCurrentUser().getId();
    }

    public Long tryGetCurrentUserId() {
        try {
            ApiResponse<UserCurrentInfoDTO> response = userClient.getCurrentUserInfo();
            if (response == null || response.getData() == null || response.getData().getId() == null) {
                return null;
            }
            return response.getData().getId();
        } catch (Exception exception) {
            log.debug("当前请求未携带可用登录态，按匿名用户处理可领券查询", exception);
            return null;
        }
    }

    public Long requireCurrentMerchantId() {
        Long merchantId = userClient.getMerchantId();
        if (merchantId == null) {
            throw CouponErrorCode.MERCHANT_REQUIRED.toException();
        }
        return merchantId;
    }

    public UserCurrentInfoDTO requireCurrentAdmin() {
        UserCurrentInfoDTO currentUser = requireCurrentUser();
        if (CollectionUtils.isEmpty(currentUser.getRoleCodes()) || !currentUser.getRoleCodes().contains(ROLE_ADMIN)) {
            throw CouponErrorCode.ADMIN_FORBIDDEN.toException();
        }
        return currentUser;
    }
}
