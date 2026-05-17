package com.lin.coupon.Controller;

import com.lin.coupon.domain.dto.CouponTemplateCreateDTO;
import com.lin.coupon.domain.dto.CouponTemplateQueryDTO;
import com.lin.coupon.domain.vo.CouponTemplateListItemVO;
import com.lin.coupon.response.ApiResponse;
import com.lin.coupon.response.PageResult;
import com.lin.coupon.service.ICouponTemplateService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/merchant/coupons/templates")
@Api(tags = "商家优惠券模板接口")
public class MerchantCouponTemplateController {

    private final ICouponTemplateService couponTemplateService;

    @PostMapping
    @ApiOperation("创建优惠券模板")
    public ApiResponse<Long> createTemplate(@Valid @RequestBody CouponTemplateCreateDTO request) {
        return ApiResponse.success("创建成功", couponTemplateService.createTemplateByMerchant(request));
    }

    @GetMapping
    @ApiOperation("分页查询自己的优惠券模板")
    public ApiResponse<PageResult<CouponTemplateListItemVO>> queryTemplates(@Valid CouponTemplateQueryDTO request) {
        return ApiResponse.success("获取成功", couponTemplateService.queryMerchantTemplates(request));
    }

    @PutMapping("/{templateId}/publish")
    @ApiOperation("发布优惠券模板")
    public ApiResponse<Void> publishTemplate(@PathVariable Long templateId) {
        couponTemplateService.publishTemplateByMerchant(templateId);
        return ApiResponse.success("发布成功", null);
    }

    @PutMapping("/{templateId}/pause")
    @ApiOperation("暂停优惠券模板")
    public ApiResponse<Void> pauseTemplate(@PathVariable Long templateId) {
        couponTemplateService.pauseTemplateByMerchant(templateId);
        return ApiResponse.success("暂停成功", null);
    }
}
