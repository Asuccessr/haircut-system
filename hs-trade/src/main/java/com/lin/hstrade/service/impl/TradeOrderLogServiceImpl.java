package com.lin.hstrade.service.impl;

import com.lin.hstrade.domain.po.TradeOrderLog;
import com.lin.hstrade.mapper.TradeOrderLogMapper;
import com.lin.hstrade.service.ITradeOrderLogService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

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

}
