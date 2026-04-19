package com.lin.hscatalog.enums;


import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 发布状态枚举
 */
@Getter
@AllArgsConstructor
public enum PublishStatus {
    
    DRAFT("DRAFT", "草稿"),
    PUBLISHED("PUBLISHED", "已发布"),
    OFFLINE("OFFLINE", "已下架");
    
    private final String code;
    private final String description;
}
