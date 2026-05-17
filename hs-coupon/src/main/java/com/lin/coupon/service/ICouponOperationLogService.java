package com.lin.coupon.service;

import com.lin.coupon.enums.CouponOperationType;
import com.lin.coupon.enums.CouponOperatorType;
import com.lin.coupon.domain.po.CouponOperationLog;
import com.lin.coupon.domain.po.UserCoupon;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 优惠券状态流转日志表 服务类
 * </p>
 *
 * @author 霖
 * @since 2026-05-16
 */
public interface ICouponOperationLogService extends IService<CouponOperationLog> {

    void saveLog(UserCoupon coupon,
                 CouponOperationType operationType,
                 Integer beforeStatus,
                 Integer afterStatus,
                 CouponOperatorType operatorType,
                 Long operatorId,
                 String orderNo,
                 String remark);
}
