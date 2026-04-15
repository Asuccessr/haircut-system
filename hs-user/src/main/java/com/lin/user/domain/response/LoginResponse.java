package com.lin.user.domain.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {
    // 登录成功后返回给前端的访问令牌
    private String token;
    // 当前登录用户主键，供后续业务分流使用
    private Long userId;
}
