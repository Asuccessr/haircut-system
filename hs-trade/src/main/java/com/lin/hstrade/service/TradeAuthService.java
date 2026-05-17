package com.lin.hstrade.service;

import com.lin.hstrade.client.UserClient;
import com.lin.hstrade.client.dto.UserCurrentInfoDTO;
import com.lin.hstrade.exception.TradeErrorCode;
import com.lin.hstrade.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

/**
 * 统一读取当前登录身份，业务层不信任前端传入的用户或商户ID。
 */
@Service
@RequiredArgsConstructor
public class TradeAuthService {

    private static final String ROLE_ADMIN = "ADMIN";

    private final UserClient userClient;

    public UserCurrentInfoDTO requireCurrentUser() {
        ApiResponse<UserCurrentInfoDTO> response = userClient.getCurrentUserInfo();
        if (response == null || response.getData() == null || response.getData().getId() == null) {
            throw TradeErrorCode.UNAUTHORIZED.toException();
        }
        return response.getData();
    }

    public Long requireCurrentUserId() {
        return requireCurrentUser().getId();
    }

    public Long requireCurrentMerchantId() {
        Long merchantId = userClient.getMerchantId();
        if (merchantId == null) {
            throw TradeErrorCode.MERCHANT_REQUIRED.toException();
        }
        return merchantId;
    }

    public UserCurrentInfoDTO requireCurrentAdmin() {
        UserCurrentInfoDTO currentUser = requireCurrentUser();
        if (CollectionUtils.isEmpty(currentUser.getRoleCodes()) || !currentUser.getRoleCodes().contains(ROLE_ADMIN)) {
            throw TradeErrorCode.ADMIN_FORBIDDEN.toException();
        }
        return currentUser;
    }
}
