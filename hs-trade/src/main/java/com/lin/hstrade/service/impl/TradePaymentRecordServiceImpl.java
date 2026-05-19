package com.lin.hstrade.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.hstrade.domain.po.TradeOrder;
import com.lin.hstrade.domain.po.TradePaymentRecord;
import com.lin.hstrade.enums.PayChannel;
import com.lin.hstrade.enums.PaymentStatus;
import com.lin.hstrade.exception.TradeErrorCode;
import com.lin.hstrade.mapper.TradePaymentRecordMapper;
import com.lin.hstrade.service.ITradePaymentRecordService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 支付记录表 服务实现类
 * </p>
 *
 * @author 霖
 * @since 2026-04-20
 */
@Service
public class TradePaymentRecordServiceImpl extends ServiceImpl<TradePaymentRecordMapper, TradePaymentRecord> implements ITradePaymentRecordService {

    @Override
    public TradePaymentRecord requireByPayNo(String payNo) {
        TradePaymentRecord payment = lambdaQuery()
                .eq(TradePaymentRecord::getPayNo, payNo)
                .one();
        if (payment == null) {
            throw TradeErrorCode.PAYMENT_NOT_FOUND.toException();
        }
        return payment;
    }

    @Override
    public TradePaymentRecord findLatestActiveByOrderId(Long orderId) {
        return lambdaQuery()
                .eq(TradePaymentRecord::getOrderId, orderId)
                .in(TradePaymentRecord::getPayStatus, List.of(PaymentStatus.UNPAID.name(), PaymentStatus.PAYING.name()))
                .orderByDesc(TradePaymentRecord::getCreatedAt)
                .last("limit 1")
                .one();
    }

    @Override
    public TradePaymentRecord createPaymentRecord(TradeOrder order, PayChannel payChannel, String payNo, LocalDateTime now) {
        TradePaymentRecord payment = new TradePaymentRecord()
                .setOrderId(order.getId())
                .setOrderNo(order.getOrderNo())
                .setPayNo(payNo)
                .setPayChannel(payChannel.name())
                .setPayStatus(PaymentStatus.PAYING.name())
                .setPayAmount(order.getPayableAmount())
                .setCreatedAt(now)
                .setUpdatedAt(now);
        if (!save(payment)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
        return payment;
    }

    @Override
    public void markCallbackFailed(TradePaymentRecord payment, String thirdPartyTradeNo, String notifyContent,
                                   String failReason, LocalDateTime now) {
        payment.setThirdPartyTradeNo(thirdPartyTradeNo)
                .setNotifyTime(now)
                .setNotifyContent(notifyContent)
                .setPayStatus(PaymentStatus.FAILED.name())
                .setFailReason(failReason)
                .setUpdatedAt(now);
        if (!updateById(payment)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
    }

    @Override
    public void markCallbackSuccess(TradePaymentRecord payment, String thirdPartyTradeNo, String notifyContent, LocalDateTime now) {
        payment.setThirdPartyTradeNo(thirdPartyTradeNo)
                .setNotifyTime(now)
                .setNotifyContent(notifyContent)
                .setPayStatus(PaymentStatus.SUCCESS.name())
                .setPayTime(now)
                .setUpdatedAt(now);
        if (!updateById(payment)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
    }

    @Override
    public void markRefundedSuccessRecords(Long orderId, LocalDateTime now) {
        lambdaUpdate()
                .eq(TradePaymentRecord::getOrderId, orderId)
                .eq(TradePaymentRecord::getPayStatus, PaymentStatus.SUCCESS.name())
                .set(TradePaymentRecord::getPayStatus, PaymentStatus.REFUNDED.name())
                .set(TradePaymentRecord::getUpdatedAt, now)
                .update();
    }

    @Override
    public void closeActiveRecords(Long orderId, String reason, LocalDateTime now) {
        lambdaUpdate()
                .eq(TradePaymentRecord::getOrderId, orderId)
                .in(TradePaymentRecord::getPayStatus, List.of(PaymentStatus.UNPAID.name(), PaymentStatus.PAYING.name()))
                .set(TradePaymentRecord::getPayStatus, PaymentStatus.CLOSED.name())
                .set(TradePaymentRecord::getFailReason, reason)
                .set(TradePaymentRecord::getUpdatedAt, now)
                .update();
    }
}
