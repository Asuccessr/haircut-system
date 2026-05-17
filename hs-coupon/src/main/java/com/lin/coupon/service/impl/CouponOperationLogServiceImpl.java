package com.lin.coupon.service.impl;

import com.lin.coupon.domain.po.CouponOperationLog;
import com.lin.coupon.domain.po.UserCoupon;
import com.lin.coupon.enums.CouponOperationType;
import com.lin.coupon.enums.CouponOperatorType;
import com.lin.coupon.mapper.CouponOperationLogMapper;
import com.lin.coupon.service.ICouponOperationLogService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * <p>
 * 优惠券状态流转日志表 服务实现类
 * </p>
 *
 * @author 霖
 * @since 2026-05-16
 */
@Service
public class CouponOperationLogServiceImpl extends ServiceImpl<CouponOperationLogMapper, CouponOperationLog> implements ICouponOperationLogService {

    @Override
    public void saveLog(UserCoupon coupon,
                        CouponOperationType operationType,
                        Integer beforeStatus,
                        Integer afterStatus,
                        CouponOperatorType operatorType,
                        Long operatorId,
                        String orderNo,
                        String remark) {
        CouponOperationLog log = new CouponOperationLog()
                .setUserCouponId(coupon.getId())
                .setTemplateId(coupon.getTemplateId())
                .setUserId(coupon.getUserId())
                .setOrderNo(trimToNull(orderNo == null ? coupon.getOrderNo() : orderNo))
                .setOperationType(operationType.name())
                .setBeforeStatus(beforeStatus)
                .setAfterStatus(afterStatus)
                .setOperatorType(operatorType.name())
                .setOperatorId(operatorId)
                .setRemark(trimToNull(remark))
                .setCreatedAt(LocalDateTime.now());
        save(log);
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
