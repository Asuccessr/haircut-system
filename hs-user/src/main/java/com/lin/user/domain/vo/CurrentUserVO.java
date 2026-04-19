package com.lin.user.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 当前登录用户信息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CurrentUserVO {

    private Long id;

    private String username;

    private String phone;

    private String email;

    private String nickname;

    private String avatar;

    private Integer gender;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime lastLoginAt;

    private String lastLoginIp;

    private List<String> roleCodes;

    private Boolean merchant;

    private Long merchantId;

    private String merchantReviewStatus;
}
