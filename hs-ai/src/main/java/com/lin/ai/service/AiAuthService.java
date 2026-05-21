package com.lin.ai.service;

import com.lin.ai.client.UserClient;
import com.lin.ai.client.dto.UserCurrentInfoDTO;
import com.lin.ai.exception.AiErrorCode;
import com.lin.common.utils.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiAuthService {

    //调用用户服务
    private final UserClient userClient;

    //获取当前用户
    public UserCurrentInfoDTO getCurrentUser() {
        ApiResponse<UserCurrentInfoDTO> response = this.userClient.getCurrentUserInfo();
        if (response == null || response.getData() == null) {
            throw AiErrorCode.USER_NOT_LOGIN.toException();
        }
        if (!Integer.valueOf(200).equals(response.getCode())) {
            throw AiErrorCode.USER_NOT_LOGIN.toException(response.getMessage());
        }
        if (response.getData().getId() == null) {
            throw AiErrorCode.USER_NOT_LOGIN.toException();
        }
        return response.getData();
    }
}
