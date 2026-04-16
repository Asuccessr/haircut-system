package com.lin.user.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 当前登录用户信息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CurrentUserVO {

    private Long userId;

    private String username;

    private String nickname;

    private String phone;

    private String avatar;

    /**
     * 账号状态：1正常 0禁用
     */
    private Integer status;

    /**
     * 角色编码集合
     */
    private List<String> roleCodes;

    /**
     * 是否商家
     */
    private Boolean merchant;

    /**
     * 商家ID，没有则为空
     */
    private Long merchantId;

    /**
     * 商家审核状态
     */
    private String merchantReviewStatus;
}