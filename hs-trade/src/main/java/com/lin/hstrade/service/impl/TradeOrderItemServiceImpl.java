package com.lin.hstrade.service.impl;

import com.lin.hstrade.domain.po.TradeOrderItem;
import com.lin.hstrade.mapper.TradeOrderItemMapper;
import com.lin.hstrade.service.ITradeOrderItemService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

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

}
