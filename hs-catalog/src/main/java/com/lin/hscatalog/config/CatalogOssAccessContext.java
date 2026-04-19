package com.lin.hscatalog.config;

import com.lin.common.context.OssAccessContext;
import com.lin.hscatalog.client.UserClient;
import com.lin.hscatalog.client.dto.UserCurrentInfoDTO;
import com.lin.hscatalog.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

@Component
@RequiredArgsConstructor
public class CatalogOssAccessContext implements OssAccessContext {

    private static final String ROLE_ADMIN = "ADMIN";

    private final UserClient userClient;

    @Override
    public Long currentUserId() {
        UserCurrentInfoDTO currentUser = currentUser();
        return currentUser == null ? null : currentUser.getId();
    }

    @Override
    public Long currentMerchantId() {
        return userClient.getMerchant();
    }

    @Override
    public boolean currentUserIsAdmin() {
        UserCurrentInfoDTO currentUser = currentUser();
        return currentUser != null
                && !CollectionUtils.isEmpty(currentUser.getRoleCodes())
                && currentUser.getRoleCodes().contains(ROLE_ADMIN);
    }

    private UserCurrentInfoDTO currentUser() {
        ApiResponse<UserCurrentInfoDTO> response = userClient.getCurrentUserInfo();
        return response == null ? null : response.getData();
    }
}
