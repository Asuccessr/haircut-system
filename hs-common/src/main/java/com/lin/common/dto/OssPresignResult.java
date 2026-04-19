package com.lin.common.dto;

import lombok.Data;

@Data
public class OssPresignResult {

    private String host;
    private String objectKey;
    private String policy;
    private String signature;
    private String accessKeyId;
    private String objectAcl;
    private Long expire;
    private String accessUrl;
    private String contentType;
    private Long maxSize;
}
