package com.lin.hsreview.enums;

import lombok.Getter;

@Getter
public enum ReviewStatus {

    VISIBLE("VISIBLE", "可见"),
    HIDDEN("HIDDEN", "已隐藏");

    private final String code;
    private final String desc;

    ReviewStatus(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ReviewStatus of(String code) {
        for (ReviewStatus status : values()) {
            if (status.code.equalsIgnoreCase(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unsupported review status: " + code);
    }
}
