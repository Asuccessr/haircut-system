package com.lin.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Data
@Component
@ConfigurationProperties(prefix = "aliyun.oss")
public class OssProperties {

    private String endpoint;
    private String accessKeyId;
    private String accessKeySecret;
    private String bucketName;
    /**
     * Optional public endpoint for browser access. Keep {@code endpoint} for OSS SDK/upload,
     * and use this when read URLs must use a public endpoint instead of an internal endpoint.
     */
    private String publicEndpoint;
    /**
     * Optional custom access domain, for example a CDN domain bound to the bucket.
     */
    private String accessDomain;
    private Long signatureExpireSeconds = 300L;

    public String normalizedEndpoint() {
        if (!StringUtils.hasText(endpoint)) {
            return null;
        }
        return endpoint.trim()
                .replaceFirst("^https?://", "")
                .replaceAll("/+$", "");
    }

    public String accessHost() {
        if (StringUtils.hasText(accessDomain)) {
            return normalizeHost(accessDomain);
        }

        String endpointForAccess = normalizedPublicEndpoint();
        if (!StringUtils.hasText(endpointForAccess)) {
            endpointForAccess = normalizedEndpoint();
        }

        return bucketHost(endpointForAccess);
    }

    public String uploadHost() {
        return bucketHost(normalizedEndpoint());
    }

    public String normalizedPublicEndpoint() {
        if (!StringUtils.hasText(publicEndpoint)) {
            return null;
        }
        return publicEndpoint.trim()
                .replaceFirst("^https?://", "")
                .replaceAll("/+$", "");
    }

    private String bucketHost(String normalizedEndpoint) {
        if (!StringUtils.hasText(bucketName) || !StringUtils.hasText(normalizedEndpoint)) {
            return null;
        }
        return "https://" + bucketName.trim() + "." + normalizedEndpoint;
    }

    private String normalizeHost(String host) {
        String normalizedHost = host.trim().replaceAll("/+$", "");
        return normalizedHost.matches("^https?://.*") ? normalizedHost : "https://" + normalizedHost;
    }

    public boolean configured() {
        return StringUtils.hasText(endpoint)
                && StringUtils.hasText(accessKeyId)
                && StringUtils.hasText(accessKeySecret)
                && StringUtils.hasText(bucketName);
    }
}
