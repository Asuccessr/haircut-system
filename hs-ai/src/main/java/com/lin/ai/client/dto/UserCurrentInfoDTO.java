package com.lin.ai.client.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class UserCurrentInfoDTO {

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
