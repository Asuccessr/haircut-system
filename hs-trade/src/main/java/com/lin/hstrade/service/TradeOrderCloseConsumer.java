package com.lin.hstrade.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lin.hstrade.config.TradeRabbitConfig;
import com.lin.hstrade.domain.dto.internal.TradeOrderCloseCommand;
import com.lin.hstrade.service.impl.TradeOrderServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 延迟关单消费者。
 */
@Component
@RequiredArgsConstructor
public class TradeOrderCloseConsumer {

    private final ObjectMapper objectMapper;
    private final TradeOrderServiceImpl tradeOrderService;

    @RabbitListener(queues = TradeRabbitConfig.CLOSE_QUEUE)
    public void consume(String payload) {
        TradeOrderCloseCommand command = readCommand(payload);
        tradeOrderService.closeExpiredOrder(command.getOrderId());
    }

    private TradeOrderCloseCommand readCommand(String payload) {
        try {
            return objectMapper.readValue(payload, TradeOrderCloseCommand.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("延迟关单消息格式不合法", exception);
        }
    }
}
