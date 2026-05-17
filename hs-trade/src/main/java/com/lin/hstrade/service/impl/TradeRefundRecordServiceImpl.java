package com.lin.hstrade.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.hstrade.domain.po.TradeOrder;
import com.lin.hstrade.domain.po.TradeRefundRecord;
import com.lin.hstrade.enums.OperatorType;
import com.lin.hstrade.enums.RefundStatus;
import com.lin.hstrade.exception.TradeErrorCode;
import com.lin.hstrade.mapper.TradeRefundRecordMapper;
import com.lin.hstrade.service.ITradeRefundRecordService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * <p>
 * 退款记录表 服务实现类
 * </p>
 *
 * @author 霖
 * @since 2026-04-20
 */
@Service
public class TradeRefundRecordServiceImpl extends ServiceImpl<TradeRefundRecordMapper, TradeRefundRecord> implements ITradeRefundRecordService {

    @Override
    public TradeRefundRecord findLatestProcessingByOrderId(Long orderId) {
        return lambdaQuery()
                .eq(TradeRefundRecord::getOrderId, orderId)
                .eq(TradeRefundRecord::getRefundStatus, RefundStatus.PROCESSING.name())
                .orderByDesc(TradeRefundRecord::getCreatedAt)
                .last("limit 1")
                .one();
    }

    @Override
    public TradeRefundRecord createProcessingRefund(TradeOrder order, String reason, OperatorType applyBy,
                                                    String refundNo, LocalDateTime now) {
        TradeRefundRecord refund = new TradeRefundRecord()
                .setOrderId(order.getId())
                .setOrderNo(order.getOrderNo())
                .setRefundNo(refundNo)
                .setRefundAmount(order.getPaidAmount())
                .setRefundStatus(RefundStatus.PROCESSING.name())
                .setRefundReason(reason)
                .setApplyBy(applyBy.name())
                .setCreatedAt(now)
                .setUpdatedAt(now);
        if (!save(refund)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
        return refund;
    }

    @Override
    public TradeRefundRecord approveRefund(TradeRefundRecord refund, LocalDateTime now) {
        refund.setRefundStatus(RefundStatus.SUCCESS.name())
                .setThirdPartyRefundNo("MOCK_REFUND_" + refund.getRefundNo())
                .setRefundTime(now)
                .setUpdatedAt(now);
        if (!updateById(refund)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
        return refund;
    }
}
