package com.lin.hstrade.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.hstrade.domain.po.TradeOrder;
import com.lin.hstrade.domain.po.TradeOrderLog;
import com.lin.hstrade.enums.OperatorType;
import com.lin.hstrade.enums.OrderAction;

/**
 * <p>
 * 订单操作日志表 服务类
 * </p>
 *
 * @author 霖
 * @since 2026-04-20
 */
public interface ITradeOrderLogService extends IService<TradeOrderLog> {

    void record(TradeOrder order, Long operatorId, OperatorType operatorType, OrderAction action,
                String beforeStatus, String afterStatus, String remark);
}
