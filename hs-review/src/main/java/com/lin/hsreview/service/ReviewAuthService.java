package com.lin.hsreview.service;

import com.lin.hsreview.client.UserClient;
import com.lin.hsreview.client.dto.UserCurrentInfoDTO;
import com.lin.hsreview.exception.ReviewErrorCode;
import com.lin.hsreview.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

@Service
@RequiredArgsConstructor
public class ReviewAuthService {

    private static final String ROLE_ADMIN = "ADMIN";

    private final UserClient userClient;

    public UserCurrentInfoDTO requireCurrentUser() {
        ApiResponse<UserCurrentInfoDTO> response = userClient.getCurrentUserInfo();
        if (response == null || response.getData() == null || response.getData().getId() == null) {
            throw ReviewErrorCode.UNAUTHORIZED.toException();
        }
        return response.getData();
    }

    public UserCurrentInfoDTO getCurrentUserOrNull() {
        try {
            return requireCurrentUser();
        } catch (Exception exception) {
            return null;
        }
    }

    public Long requireCurrentUserId() {
        return requireCurrentUser().getId();
    }

    public Long requireCurrentMerchantId() {
        Long merchantId = userClient.getMerchantId();
        if (merchantId == null) {
            throw ReviewErrorCode.MERCHANT_REQUIRED.toException();
        }
        return merchantId;
    }

    public UserCurrentInfoDTO requireCurrentAdmin() {
        UserCurrentInfoDTO currentUser = requireCurrentUser();
        if (CollectionUtils.isEmpty(currentUser.getRoleCodes()) || !currentUser.getRoleCodes().contains(ROLE_ADMIN)) {
            throw ReviewErrorCode.ADMIN_FORBIDDEN.toException();
        }
        return currentUser;
    }
}
