package com.lin.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户角色枚举
 */
@Getter
@AllArgsConstructor
public enum UserType {

    USER("USER", "普通用户"),
    ADMIN("ADMIN", "管理员"),
    MERCHANT("MERCHANT", "商家");

    private final String code;
    private final String description;
}
