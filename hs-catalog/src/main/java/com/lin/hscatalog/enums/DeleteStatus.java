package com.lin.hscatalog.enums;


import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 删除状态枚举
 */
@Getter
@AllArgsConstructor
public enum DeleteStatus {
    
    NOT_DELETED(0, "未删除"),
    DELETED(1, "已删除");
    
    private final Integer code;
    private final String description;
}
