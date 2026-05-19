package com.lin.user.Controller;

import com.lin.user.domain.response.ApiResponse;
import com.lin.user.domain.vo.InternalMerchantPlatformCouponPreferenceVO;
import com.lin.user.domain.vo.MerchantSimpleVO;
import com.lin.user.service.IMerchantService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/internal/merchants")
@RequiredArgsConstructor
@Api(tags = "商家内部接口")
public class InternalMerchantController {

    private final IMerchantService merchantService;

    @PostMapping("/simple")
    @ApiOperation("目录服务批量查询商家店名")
    public ApiResponse<List<MerchantSimpleVO>> listMerchantSimple(@RequestBody(required = false) List<Long> merchantIds) {
        return ApiResponse.success("获取成功", merchantService.listMerchantSimple(merchantIds));
    }

    @GetMapping("/{merchantId}/platform-coupon-preference")
    @ApiOperation("查询商户是否允许使用平台券")
    public ApiResponse<InternalMerchantPlatformCouponPreferenceVO> getPlatformCouponPreference(@PathVariable Long merchantId) {
        return ApiResponse.success("获取成功", merchantService.getMerchantPlatformCouponPreference(merchantId));
    }
}
