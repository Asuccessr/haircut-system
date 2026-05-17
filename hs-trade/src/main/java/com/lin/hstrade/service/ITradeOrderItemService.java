package com.lin.hstrade.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.hstrade.domain.po.TradeOrderItem;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * <p>
 * 交易订单项表 服务类
 * </p>
 *
 * @author 霖
 * @since 2026-04-20
 */
public interface ITradeOrderItemService extends IService<TradeOrderItem> {

    TradeOrderItem requireByOrderId(Long orderId);

    List<TradeOrderItem> listByOrderIds(Collection<Long> orderIds);

    TradeOrderItem saveSnapshotItem(Long orderId, TradeSnapshot snapshot, LocalDateTime now);
}
