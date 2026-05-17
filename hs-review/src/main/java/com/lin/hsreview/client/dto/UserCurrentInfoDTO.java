package com.lin.hsreview.client.dto;

import lombok.Data;

import java.util.List;

@Data
public class UserCurrentInfoDTO {

    private Long id;
    private String username;
    private String nickname;
    private String avatar;
    private List<String> roleCodes;
    private Boolean merchant;
    private Long merchantId;
}
