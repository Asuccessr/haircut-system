package com.lin.user.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 登录返回结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginVO {

    /**
     * 访问令牌
     */
    private String accessToken;

    /**
     * 刷新令牌
     */
    private String refreshToken;

    /**
     * Bearer
     */
    private String tokenType;

    /**
     * accessToken过期时间，单位秒
     */
    private Long expiresIn;

    /**
     * 用户ID
     */
    private Long userId;

    private String username;

    private String nickname;

    private String avatar;

    /**
     * 角色编码集合，例如 CUSTOMER / MERCHANT / ADMIN
     */
    private List<String> roleCodes;

    /**
     * 是否商家
     */
    private Boolean merchant;

    /**
     * 商家审核状态，没有商家资料可为空
     * PENDING / APPROVED / REJECTED
     */
    private String merchantReviewStatus;
}