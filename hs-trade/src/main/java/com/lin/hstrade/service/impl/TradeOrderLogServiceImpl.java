package com.lin.hstrade.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.hstrade.domain.po.TradeOrder;
import com.lin.hstrade.domain.po.TradeOrderLog;
import com.lin.hstrade.enums.OperatorType;
import com.lin.hstrade.enums.OrderAction;
import com.lin.hstrade.exception.TradeErrorCode;
import com.lin.hstrade.mapper.TradeOrderLogMapper;
import com.lin.hstrade.service.ITradeOrderLogService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * <p>
 * 订单操作日志表 服务实现类
 * </p>
 *
 * @author 霖
 * @since 2026-04-20
 */
@Service
public class TradeOrderLogServiceImpl extends ServiceImpl<TradeOrderLogMapper, TradeOrderLog> implements ITradeOrderLogService {

    @Override
    public void record(TradeOrder order, Long operatorId, OperatorType operatorType, OrderAction action,
                       String beforeStatus, String afterStatus, String remark) {
        TradeOrderLog log = new TradeOrderLog()
                .setOrderId(order.getId())
                .setOrderNo(order.getOrderNo())
                .setOperatorId(operatorId)
                .setOperatorType(operatorType.name())
                .setAction(action.name())
                .setBeforeStatus(beforeStatus)
                .setAfterStatus(afterStatus)
                .setRemark(remark)
                .setCreatedAt(LocalDateTime.now());
        if (!save(log)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
    }
}
