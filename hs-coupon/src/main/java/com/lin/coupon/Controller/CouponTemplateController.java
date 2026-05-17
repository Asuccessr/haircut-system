package com.lin.coupon.Controller;

import com.lin.coupon.domain.vo.AvailableCouponTemplateVO;
import com.lin.coupon.response.ApiResponse;
import com.lin.coupon.service.ICouponTemplateService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * <p>
 * 用户端优惠券模板接口
 * </p>
 *
 * @author 霖
 * @since 2026-05-16
 */
@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/coupons/templates")
@Api(tags = "用户端优惠券模板接口")
public class CouponTemplateController {

    private final ICouponTemplateService couponTemplateService;

    @GetMapping("/available")
    @ApiOperation("查询当前店铺可领取优惠券")
    public ApiResponse<List<AvailableCouponTemplateVO>> queryAvailableTemplates(
            @RequestParam @NotNull(message = "商家ID不能为空") Long merchantId) {
        return ApiResponse.success("获取成功", couponTemplateService.queryAvailableTemplates(merchantId));
    }
}
