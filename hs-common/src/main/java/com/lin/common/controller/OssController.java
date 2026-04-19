package com.lin.common.controller;

import com.lin.common.context.OssAccessContext;
import com.lin.common.dto.OssPresignResult;
import com.lin.common.service.OssService;
import com.lin.common.utils.ApiResponse;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Api(tags = "OSS 文件上传")
@RestController
@RequestMapping("/oss")
@RequiredArgsConstructor
public class OssController {

    private final OssService ossService;
    private final OssAccessContext ossAccessContext;

    @GetMapping("/presign")
    @ApiOperation("获取 OSS 表单直传签名")
    public ApiResponse<OssPresignResult> getPresignUrl(@RequestParam String scene,
                                                       @RequestParam String filename,
                                                       @RequestParam String contentType,
                                                       @RequestParam Long fileSize) {
        // 前端先拿签名再直传 OSS，后端只暴露临时上传凭证。
        OssPresignResult result = ossService.generatePresignedUrl(scene, filename, contentType, fileSize, ossAccessContext);
        return ApiResponse.success("获取上传签名成功", result);
    }
}
