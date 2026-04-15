package com.lin.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户类型枚举
 */
@Getter
@AllArgsConstructor
public enum UserType {
    
    /**
     * 普通用户
     */
    USER("USER", "普通用户"),
    
    /**
     * 管理员
     */
    ADMIN("ADMIN", "管理员"),
    
    /**
     * 商家
     */
    MERCHANT("MERCHANT", "商家");
    
    private final String code;
    private final String description;
    
    /**
     * 根据code获取枚举
     * @param code 用户类型编码
     * @return 用户类型枚举
     */
    public static UserType fromCode(String code) {
        for (UserType userType : values()) {
            if (userType.getCode().equals(code)) {
                return userType;
            }
        }
        throw new IllegalArgumentException("无效的用户类型: " + code);
    }
}
