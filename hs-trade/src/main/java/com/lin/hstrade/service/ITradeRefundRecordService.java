package com.lin.hstrade.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.hstrade.domain.po.TradeOrder;
import com.lin.hstrade.domain.po.TradeRefundRecord;
import com.lin.hstrade.enums.OperatorType;

import java.time.LocalDateTime;

/**
 * <p>
 * 退款记录表 服务类
 * </p>
 *
 * @author 霖
 * @since 2026-04-20
 */
public interface ITradeRefundRecordService extends IService<TradeRefundRecord> {

    TradeRefundRecord findLatestProcessingByOrderId(Long orderId);

    TradeRefundRecord createProcessingRefund(TradeOrder order, String reason, OperatorType applyBy,
                                             String refundNo, LocalDateTime now);

    TradeRefundRecord approveRefund(TradeRefundRecord refund, LocalDateTime now);
}
