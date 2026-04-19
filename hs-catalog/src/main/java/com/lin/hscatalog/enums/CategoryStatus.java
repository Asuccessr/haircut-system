package com.lin.hscatalog.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 分类状态枚举
 */
@Getter
@AllArgsConstructor
public enum CategoryStatus {
    
    DISABLED(0, "禁用"),
    ENABLED(1, "启用");
    
    private final Integer code;
    private final String description;
}
