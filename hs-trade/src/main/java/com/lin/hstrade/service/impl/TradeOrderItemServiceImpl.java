package com.lin.hstrade.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.hstrade.domain.po.TradeOrderItem;
import com.lin.hstrade.exception.TradeErrorCode;
import com.lin.hstrade.mapper.TradeOrderItemMapper;
import com.lin.hstrade.service.ITradeOrderItemService;
import com.lin.hstrade.service.TradeSnapshot;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * <p>
 * 交易订单项表 服务实现类
 * </p>
 *
 * @author 霖
 * @since 2026-04-20
 */
@Service
public class TradeOrderItemServiceImpl extends ServiceImpl<TradeOrderItemMapper, TradeOrderItem> implements ITradeOrderItemService {

    @Override
    public TradeOrderItem requireByOrderId(Long orderId) {
        TradeOrderItem item = lambdaQuery()
                .eq(TradeOrderItem::getOrderId, orderId)
                .one();
        if (item == null) {
            throw TradeErrorCode.ORDER_NOT_FOUND.toException();
        }
        return item;
    }

    @Override
    public List<TradeOrderItem> listByOrderIds(Collection<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return Collections.emptyList();
        }
        return lambdaQuery()
                .in(TradeOrderItem::getOrderId, orderIds)
                .list();
    }

    @Override
    public TradeOrderItem saveSnapshotItem(Long orderId, TradeSnapshot snapshot, LocalDateTime now) {
        TradeOrderItem item = new TradeOrderItem()
                .setOrderId(orderId)
                .setServiceId(snapshot.service().getServiceId())
                .setServiceName(snapshot.service().getServiceName())
                .setCoverUrl(snapshot.service().getCoverUrl())
                .setCategoryId(snapshot.service().getCategoryId())
                .setPrice(snapshot.service().getPrice())
                .setDuration(snapshot.service().getDuration())
                .setQuantity(1)
                .setSupportHomeService(snapshot.service().getSupportHomeService())
                .setAppointmentDate(snapshot.appointment().getAppointmentDate())
                .setStartTime(snapshot.appointment().getStartTime())
                .setEndTime(snapshot.appointment().getEndTime())
                .setCreatedAt(now);
        if (!save(item)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
        return item;
    }
}
