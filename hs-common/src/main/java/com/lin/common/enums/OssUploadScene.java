package com.lin.common.enums;

import com.lin.common.exception.OssBizException;
import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.Arrays;

@Getter
public enum OssUploadScene {

    USER_AVATAR("user/avatar", 2 * 1024 * 1024L),
    MERCHANT_LOGO("merchant/logo", 5 * 1024 * 1024L),
    SERVICE_COVER("catalog/service", 10 * 1024 * 1024L),
    SERVICE_MEDIA("catalog/service", 10 * 1024 * 1024L),
    REVIEW_MEDIA("review/media", 10 * 1024 * 1024L);

    private final String baseDir;
    private final long maxSize;

    OssUploadScene(String baseDir, long maxSize) {
        this.baseDir = baseDir;
        this.maxSize = maxSize;
    }

    public static OssUploadScene from(String value) {
        return Arrays.stream(values())
                .filter(scene -> scene.name().equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new OssBizException(HttpStatus.BAD_REQUEST, 40041, "上传场景不合法"));
    }

    public boolean requiresMerchant() {
        return this == MERCHANT_LOGO || this == SERVICE_COVER || this == SERVICE_MEDIA;
    }
}
