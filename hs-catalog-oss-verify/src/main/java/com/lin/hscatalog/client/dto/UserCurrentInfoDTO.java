package com.lin.hscatalog.client.dto;

import lombok.Data;

import java.util.List;

/**
 * hs-user 当前登录用户信息精简视图
 */
@Data
public class UserCurrentInfoDTO {

    private Long id;

    private List<String> roleCodes;
}
