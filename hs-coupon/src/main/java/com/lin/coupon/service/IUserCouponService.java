package com.lin.coupon.service;

import com.lin.coupon.domain.dto.ClaimCouponDTO;
import com.lin.coupon.domain.dto.MyCouponQueryDTO;
import com.lin.coupon.domain.dto.internal.CouponBestCalculateRequest;
import com.lin.coupon.domain.dto.internal.CouponConsumeRequest;
import com.lin.coupon.domain.dto.internal.CouponLockRequest;
import com.lin.coupon.domain.dto.internal.CouponRollbackRequest;
import com.lin.coupon.domain.dto.internal.CouponSelectedCalculateRequest;
import com.lin.coupon.domain.po.UserCoupon;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.coupon.domain.vo.CouponCalculationVO;
import com.lin.coupon.domain.vo.CouponClaimRequestStatusVO;
import com.lin.coupon.domain.vo.CouponClaimSubmitVO;
import com.lin.coupon.domain.vo.UserCouponListItemVO;
import com.lin.coupon.response.PageResult;

/**
 * <p>
 * 用户优惠券实例表 服务类
 * </p>
 *
 * @author 霖
 * @since 2026-05-16
 */
public interface IUserCouponService extends IService<UserCoupon> {

    CouponClaimSubmitVO claimCoupon(ClaimCouponDTO request);

    CouponClaimRequestStatusVO getClaimRequestStatus(String requestId);

    PageResult<UserCouponListItemVO> queryMyCoupons(MyCouponQueryDTO request);

    CouponCalculationVO calculateBestCoupon(CouponBestCalculateRequest request);

    CouponCalculationVO calculateSelectedCoupon(CouponSelectedCalculateRequest request);

    boolean lockCoupon(CouponLockRequest request);

    boolean consumeCoupon(CouponConsumeRequest request);

    boolean rollbackCoupon(CouponRollbackRequest request);
}
