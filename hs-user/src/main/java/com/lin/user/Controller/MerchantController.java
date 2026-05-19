package com.lin.user.Controller;

import com.lin.user.domain.dto.MerchantRegistDTO;
import com.lin.user.domain.dto.MerchantPlatformCouponPreferenceUpdateDTO;
import com.lin.user.domain.response.ApiResponse;
import com.lin.user.domain.vo.MerchantInfoVO;
import com.lin.user.domain.vo.MerchantPlatformCouponPreferenceVO;
import com.lin.user.service.IMerchantService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商家模块控制器
 */
@RestController
@RequestMapping("/merchant")
@RequiredArgsConstructor
@Api(tags = "商家接口")
public class MerchantController {

    private final IMerchantService merchantService;

    /**
     * 入驻接口：始终绑定当前登录用户，不允许前端指定 userId。
     */
    @PostMapping("/add")
    @ApiOperation("商家注册")
    public ApiResponse<Void> addMerchant(@Valid @ModelAttribute MerchantRegistDTO merchantDTO) {
        merchantService.addMerchant(merchantDTO);
        return ApiResponse.success("商家入驻成功", null);
    }

    /**
     * 分流接口：查询当前登录用户名下是否已有商户。
     */
    @GetMapping("/info")
    @ApiOperation("商家信息查询")
    public ApiResponse<MerchantInfoVO> merchantInfo(@RequestParam(required = false) Long userId) {
        return ApiResponse.success("查询商家信息成功", merchantService.merchantInfo());
    }

    @GetMapping("/platform-coupon-preference")
    @ApiOperation("查询当前商户的平台券使用偏好")
    public ApiResponse<MerchantPlatformCouponPreferenceVO> getPlatformCouponPreference() {
        return ApiResponse.success("查询成功", merchantService.getCurrentPlatformCouponPreference());
    }

    @PutMapping("/platform-coupon-preference")
    @ApiOperation("更新当前商户的平台券使用偏好")
    public ApiResponse<MerchantPlatformCouponPreferenceVO> updatePlatformCouponPreference(
            @Valid @RequestBody MerchantPlatformCouponPreferenceUpdateDTO request) {
        return ApiResponse.success("更新成功",
                merchantService.updateCurrentPlatformCouponPreference(request.getAllowPlatformCoupons()));
    }
}
