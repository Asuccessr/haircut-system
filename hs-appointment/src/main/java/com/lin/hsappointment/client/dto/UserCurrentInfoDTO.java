package com.lin.hsappointment.client.dto;

import lombok.Data;

import java.util.List;

@Data
public class UserCurrentInfoDTO {

    private Long id;
    private String username;
    private List<String> roleCodes;
    private Boolean merchant;
    private Long merchantId;
    private String merchantReviewStatus;
}
