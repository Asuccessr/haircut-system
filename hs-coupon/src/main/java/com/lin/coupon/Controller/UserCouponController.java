package com.lin.coupon.Controller;

import com.lin.coupon.domain.dto.ClaimCouponDTO;
import com.lin.coupon.domain.dto.MyCouponQueryDTO;
import com.lin.coupon.domain.vo.UserCouponListItemVO;
import com.lin.coupon.response.ApiResponse;
import com.lin.coupon.response.PageResult;
import com.lin.coupon.service.IUserCouponService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 用户端优惠券接口
 * </p>
 *
 * @author 霖
 * @since 2026-05-16
 */
@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/coupons")
@Api(tags = "用户端优惠券接口")
public class UserCouponController {

    private final IUserCouponService userCouponService;

    @PostMapping("/claim")
    @ApiOperation("领取优惠券")
    public ApiResponse<Void> claimCoupon(@Valid @RequestBody ClaimCouponDTO request) {
        userCouponService.claimCoupon(request);
        return ApiResponse.success("领取成功", null);
    }

    @GetMapping("/my-coupons")
    @ApiOperation("我的优惠券")
    public ApiResponse<PageResult<UserCouponListItemVO>> queryMyCoupons(@Valid MyCouponQueryDTO request) {
        return ApiResponse.success("获取成功", userCouponService.queryMyCoupons(request));
    }
}
