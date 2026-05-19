package com.lin.hstrade.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lin.hstrade.config.TradeRabbitConfig;
import com.lin.hstrade.domain.dto.OrderCreateDTO;
import com.lin.hstrade.domain.dto.internal.TradeOrderCreateCommand;
import com.lin.hstrade.domain.vo.OrderCreateVO;
import com.lin.hstrade.exception.TradeBizException;
import com.lin.hstrade.service.impl.TradeOrderServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 秒杀建单消费者。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TradeOrderCreateConsumer {

    private final ObjectMapper objectMapper;
    private final TradeOrderServiceImpl tradeOrderService;
    private final TradeOrderAsyncService tradeOrderAsyncService;

    @RabbitListener(queues = TradeRabbitConfig.CREATE_QUEUE)
    public void consume(String payload) {
        TradeOrderCreateCommand command = readCommand(payload);
        OrderCreateDTO request = new OrderCreateDTO();
        request.setAppointmentId(command.getAppointmentId());
        request.setCouponId(command.getCouponId());
        request.setUserRemark(command.getUserRemark());
        try {
            OrderCreateVO result = tradeOrderService.createOrderForAsync(command.getUserId(), request);
            tradeOrderAsyncService.markSuccess(command.getRequestId(), result);
        } catch (TradeBizException exception) {
            log.warn("异步建单失败，requestId={}, appointmentId={}, userId={}",
                    command.getRequestId(), command.getAppointmentId(), command.getUserId(), exception);
            tradeOrderAsyncService.markFailed(command.getUserId(), request, command.getRequestId(), exception.getMessage());
        } catch (RuntimeException exception) {
            log.error("异步建单异常，requestId={}, appointmentId={}, userId={}",
                    command.getRequestId(), command.getAppointmentId(), command.getUserId(), exception);
            tradeOrderAsyncService.markFailed(command.getUserId(), request, command.getRequestId(), "系统繁忙，请稍后重试");
        }
    }

    private TradeOrderCreateCommand readCommand(String payload) {
        try {
            return objectMapper.readValue(payload, TradeOrderCreateCommand.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("异步建单消息格式不合法", exception);
        }
    }
}
