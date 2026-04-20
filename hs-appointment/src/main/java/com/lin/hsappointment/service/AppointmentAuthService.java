package com.lin.hsappointment.service;

import com.lin.hsappointment.client.UserClient;
import com.lin.hsappointment.client.dto.UserCurrentInfoDTO;
import com.lin.hsappointment.exception.AppointmentErrorCode;
import com.lin.hsappointment.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

/**
 * 统一读取当前登录身份，避免业务层信任前端传入的用户或商户ID。
 */
@Service
@RequiredArgsConstructor
public class AppointmentAuthService {

    private static final String ROLE_ADMIN = "ADMIN";

    private final UserClient userClient;

    public UserCurrentInfoDTO requireCurrentUser() {
        ApiResponse<UserCurrentInfoDTO> response = userClient.getCurrentUserInfo();
        if (response == null || response.getData() == null || response.getData().getId() == null) {
            throw AppointmentErrorCode.UNAUTHORIZED.toException();
        }
        return response.getData();
    }

    public Long requireCurrentUserId() {
        return requireCurrentUser().getId();
    }

    public Long requireCurrentMerchantId() {
        Long merchantId = userClient.getMerchantId();
        if (merchantId == null) {
            throw AppointmentErrorCode.MERCHANT_REQUIRED.toException();
        }
        return merchantId;
    }

    public UserCurrentInfoDTO requireCurrentAdmin() {
        UserCurrentInfoDTO currentUser = requireCurrentUser();
        if (CollectionUtils.isEmpty(currentUser.getRoleCodes()) || !currentUser.getRoleCodes().contains(ROLE_ADMIN)) {
            throw AppointmentErrorCode.ADMIN_FORBIDDEN.toException();
        }
        return currentUser;
    }
}
