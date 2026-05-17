package com.lin.coupon.mapper;

import com.lin.coupon.domain.po.UserCoupon;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 用户优惠券实例表 Mapper 接口
 * </p>
 *
 * @author 霖
 * @since 2026-05-16
 */
public interface UserCouponMapper extends BaseMapper<UserCoupon> {

    Integer countReceivedByUser(@Param("userId") Long userId, @Param("templateId") Long templateId);

    List<UserCoupon> selectNeedExpireByUser(@Param("userId") Long userId, @Param("now") LocalDateTime now);

    UserCoupon selectNeedExpireById(@Param("userCouponId") Long userCouponId, @Param("now") LocalDateTime now);

    int expireCoupon(@Param("userCouponId") Long userCouponId,
                     @Param("version") Integer version,
                     @Param("now") LocalDateTime now);

    List<UserCoupon> selectApplicableCoupons(@Param("userId") Long userId,
                                             @Param("merchantId") Long merchantId,
                                             @Param("now") LocalDateTime now);

    UserCoupon selectByOrderNo(@Param("orderNo") String orderNo);

    int lockCoupon(@Param("userCouponId") Long userCouponId,
                   @Param("orderNo") String orderNo,
                   @Param("version") Integer version,
                   @Param("now") LocalDateTime now);

    int consumeCoupon(@Param("userCouponId") Long userCouponId,
                      @Param("orderNo") String orderNo,
                      @Param("version") Integer version,
                      @Param("now") LocalDateTime now);

    int rollbackCoupon(@Param("userCouponId") Long userCouponId,
                       @Param("orderNo") String orderNo,
                       @Param("version") Integer version,
                       @Param("now") LocalDateTime now);
}
