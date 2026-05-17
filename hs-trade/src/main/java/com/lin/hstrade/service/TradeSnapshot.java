package com.lin.hstrade.service;

import com.lin.hstrade.client.dto.AppointmentDTO;
import com.lin.hstrade.client.dto.CatalogServiceDTO;

/**
 * 交易快照，封装一次下单所需的预约与服务信息。
 */
public record TradeSnapshot(AppointmentDTO appointment, CatalogServiceDTO service) {
}
