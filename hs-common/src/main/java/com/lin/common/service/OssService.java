package com.lin.common.service;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.common.utils.BinaryUtil;
import com.aliyun.oss.model.MatchMode;
import com.aliyun.oss.model.PolicyConditions;
import com.lin.common.config.OssProperties;
import com.lin.common.context.OssAccessContext;
import com.lin.common.dto.OssPresignResult;
import com.lin.common.enums.OssUploadScene;
import com.lin.common.exception.OssBizException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OssService {

    private static final String OBJECT_ACL_PUBLIC_READ = "public-read";

    private static final Map<String, String> IMAGE_EXTENSIONS = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp"
    );

    private final OssProperties ossProperties;

    public OssPresignResult generatePresignedUrl(String sceneValue,
                                                 String filename,
                                                 String contentType,
                                                 Long fileSize,
                                                 OssAccessContext accessContext) {
        OssUploadScene scene = OssUploadScene.from(sceneValue);
        validateConfig();
        validateImage(filename, contentType, fileSize, scene);

        Long userId = requireCurrentUserId(accessContext);
        Long merchantId = scene.requiresMerchant() ? requireCurrentMerchantId(accessContext) : null;
        String objectKey = generateObjectKey(scene, userId, merchantId, filename, contentType);

        OSS ossClient = new OSSClientBuilder().build(
                ossProperties.normalizedEndpoint(),
                ossProperties.getAccessKeyId(),
                ossProperties.getAccessKeySecret()
        );
        try {
            long expireEndTime = System.currentTimeMillis() + ossProperties.getSignatureExpireSeconds() * 1000;
            PolicyConditions policyConds = new PolicyConditions();
            // policy 同时限制目录和大小，避免前端拿到签名后上传到其它目录。
            policyConds.addConditionItem(PolicyConditions.COND_CONTENT_LENGTH_RANGE, 1, scene.getMaxSize());
            policyConds.addConditionItem(MatchMode.StartWith, PolicyConditions.COND_KEY, objectKeyPrefix(objectKey));
            policyConds.addConditionItem(MatchMode.Exact, "Content-Type", contentType);
            policyConds.addConditionItem(MatchMode.Exact, "x-oss-object-acl", OBJECT_ACL_PUBLIC_READ);

            String postPolicy = ossClient.generatePostPolicy(new Date(expireEndTime), policyConds);
            String encodedPolicy = BinaryUtil.toBase64String(postPolicy.getBytes(StandardCharsets.UTF_8));
            String signature = ossClient.calculatePostSignature(postPolicy);

            String uploadHost = ossProperties.uploadHost();
            String accessHost = ossProperties.accessHost();
            OssPresignResult result = new OssPresignResult();
            result.setHost(uploadHost);
            result.setObjectKey(objectKey);
            result.setPolicy(encodedPolicy);
            result.setSignature(signature);
            result.setAccessKeyId(ossProperties.getAccessKeyId());
            result.setObjectAcl(OBJECT_ACL_PUBLIC_READ);
            result.setExpire(expireEndTime);
            result.setAccessUrl(accessHost + "/" + objectKey);
            result.setContentType(contentType);
            result.setMaxSize(scene.getMaxSize());
            return result;
        } finally {
            ossClient.shutdown();
        }
    }

    public boolean isTrustedAccessUrl(String url) {
        if (!StringUtils.hasText(url)) {
            return true;
        }
        String trimmedUrl = url.trim();
        String accessHost = ossProperties.accessHost();
        String uploadHost = ossProperties.uploadHost();
        return (StringUtils.hasText(accessHost) && trimmedUrl.startsWith(accessHost + "/"))
                || (StringUtils.hasText(uploadHost) && trimmedUrl.startsWith(uploadHost + "/"));
    }

    private void validateConfig() {
        if (!ossProperties.configured()) {
            throw new OssBizException(HttpStatus.INTERNAL_SERVER_ERROR, 50041, "OSS 配置未完成，请检查 Nacos 的 oss-spring.yaml");
        }
    }

    private void validateImage(String filename, String contentType, Long fileSize, OssUploadScene scene) {
        if (!StringUtils.hasText(filename)) {
            throw new OssBizException(HttpStatus.BAD_REQUEST, 40042, "文件名不能为空");
        }
        if (!IMAGE_EXTENSIONS.containsKey(contentType)) {
            throw new OssBizException(HttpStatus.BAD_REQUEST, 40043, "只支持 jpg、png、webp 图片");
        }
        if (fileSize == null || fileSize <= 0) {
            throw new OssBizException(HttpStatus.BAD_REQUEST, 40044, "文件大小不能为空");
        }
        if (fileSize > scene.getMaxSize()) {
            throw new OssBizException(HttpStatus.BAD_REQUEST, 40045, "图片大小超过限制");
        }
    }

    private Long requireCurrentUserId(OssAccessContext accessContext) {
        Long userId = accessContext == null ? null : accessContext.currentUserId();
        if (userId == null) {
            throw new OssBizException(HttpStatus.UNAUTHORIZED, 40141, "请先登录后再上传图片");
        }
        return userId;
    }

    private Long requireCurrentMerchantId(OssAccessContext accessContext) {
        Long merchantId = accessContext == null ? null : accessContext.currentMerchantId();
        if (merchantId == null) {
            throw new OssBizException(HttpStatus.FORBIDDEN, 40341, "当前账号不是商家，不能上传商家图片");
        }
        return merchantId;
    }

    private String generateObjectKey(OssUploadScene scene, Long userId, Long merchantId, String filename, String contentType) {
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String ownerId = scene.requiresMerchant() ? String.valueOf(merchantId) : String.valueOf(userId);
        String extension = resolveExtension(filename, contentType);
        return scene.getBaseDir() + "/" + ownerId + "/" + datePath + "/" + UUID.randomUUID().toString().replace("-", "") + extension;
    }

    private String resolveExtension(String filename, String contentType) {
        String normalizedFilename = filename.trim().toLowerCase();
        int dotIndex = normalizedFilename.lastIndexOf(".");
        if (dotIndex >= 0) {
            String extension = normalizedFilename.substring(dotIndex);
            if (IMAGE_EXTENSIONS.containsValue(extension) || ".jpeg".equals(extension)) {
                return ".jpeg".equals(extension) ? ".jpg" : extension;
            }
        }
        return IMAGE_EXTENSIONS.get(contentType);
    }

    private String objectKeyPrefix(String objectKey) {
        int lastSlashIndex = objectKey.lastIndexOf("/");
        return lastSlashIndex < 0 ? objectKey : objectKey.substring(0, lastSlashIndex + 1);
    }
}
