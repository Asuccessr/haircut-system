package com.lin.hstrade.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.hstrade.domain.po.TradeOrder;
import com.lin.hstrade.domain.po.TradePaymentRecord;
import com.lin.hstrade.enums.PayChannel;

import java.time.LocalDateTime;

/**
 * <p>
 * 支付记录表 服务类
 * </p>
 *
 * @author 霖
 * @since 2026-04-20
 */
public interface ITradePaymentRecordService extends IService<TradePaymentRecord> {

    TradePaymentRecord requireByPayNo(String payNo);

    TradePaymentRecord findLatestActiveByOrderId(Long orderId);

    TradePaymentRecord createPaymentRecord(TradeOrder order, PayChannel payChannel, String payNo, LocalDateTime now);

    void markCallbackFailed(TradePaymentRecord payment, String thirdPartyTradeNo, String notifyContent,
                            String failReason, LocalDateTime now);

    void markCallbackSuccess(TradePaymentRecord payment, String thirdPartyTradeNo, String notifyContent, LocalDateTime now);

    void markRefundedSuccessRecords(Long orderId, LocalDateTime now);

    void closeActiveRecords(Long orderId, String reason, LocalDateTime now);
}
