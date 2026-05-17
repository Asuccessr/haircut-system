package com.lin.hsreview.enums;

public enum ReviewSort {

    LATEST("latest"),
    HIGHEST("highest"),
    LOWEST("lowest");

    private final String code;

    ReviewSort(String code) {
        this.code = code;
    }

    public static ReviewSort of(String code) {
        if (code == null || code.isBlank()) {
            return LATEST;
        }
        for (ReviewSort sort : values()) {
            if (sort.code.equalsIgnoreCase(code)) {
                return sort;
            }
        }
        return LATEST;
    }
}
