package com.lin.coupon.Controller;

import com.lin.coupon.domain.dto.internal.CouponBestCalculateRequest;
import com.lin.coupon.domain.dto.internal.CouponConsumeRequest;
import com.lin.coupon.domain.dto.internal.CouponLockRequest;
import com.lin.coupon.domain.dto.internal.CouponRollbackRequest;
import com.lin.coupon.domain.dto.internal.CouponSelectedCalculateRequest;
import com.lin.coupon.domain.vo.CouponCalculationVO;
import com.lin.coupon.response.ApiResponse;
import com.lin.coupon.service.IUserCouponService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/internal/coupons")
@Api(tags = "优惠券内部接口")
public class InternalCouponController {

    private final IUserCouponService userCouponService;

    @PostMapping("/calculate-best")
    @ApiOperation("计算最优优惠券")
    public ApiResponse<CouponCalculationVO> calculateBest(@Valid @RequestBody CouponBestCalculateRequest request) {
        return ApiResponse.success("计算成功", userCouponService.calculateBestCoupon(request));
    }

    @PostMapping("/calculate-selected")
    @ApiOperation("计算指定优惠券")
    public ApiResponse<CouponCalculationVO> calculateSelected(@Valid @RequestBody CouponSelectedCalculateRequest request) {
        return ApiResponse.success("计算成功", userCouponService.calculateSelectedCoupon(request));
    }

    @PutMapping("/lock")
    @ApiOperation("锁定优惠券")
    public ApiResponse<Boolean> lockCoupon(@Valid @RequestBody CouponLockRequest request) {
        return ApiResponse.success("锁定成功", userCouponService.lockCoupon(request));
    }

    @PutMapping("/consume")
    @ApiOperation("核销优惠券")
    public ApiResponse<Boolean> consumeCoupon(@Valid @RequestBody CouponConsumeRequest request) {
        return ApiResponse.success("核销成功", userCouponService.consumeCoupon(request));
    }

    @PutMapping("/rollback")
    @ApiOperation("回滚优惠券锁定")
    public ApiResponse<Boolean> rollbackCoupon(@Valid @RequestBody CouponRollbackRequest request) {
        return ApiResponse.success("回滚成功", userCouponService.rollbackCoupon(request));
    }
}
