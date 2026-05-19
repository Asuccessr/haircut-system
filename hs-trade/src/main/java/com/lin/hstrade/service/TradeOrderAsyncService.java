package com.lin.hstrade.service;

import cn.hutool.core.util.IdUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lin.hstrade.config.TradeRabbitConfig;
import com.lin.hstrade.domain.dto.OrderCreateDTO;
import com.lin.hstrade.domain.dto.internal.TradeOrderCloseCommand;
import com.lin.hstrade.domain.dto.internal.TradeOrderCreateCommand;
import com.lin.hstrade.domain.vo.OrderCreateVO;
import com.lin.hstrade.enums.AsyncRequestStatus;
import com.lin.hstrade.exception.TradeErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 交易异步协调器。
 * 负责秒杀建单请求状态、幂等键以及延迟关单消息投递。
 */
@Service
@RequiredArgsConstructor
public class TradeOrderAsyncService {

    private static final Duration REQUEST_TTL = Duration.ofHours(24);
    private static final Duration IDEMPOTENT_TTL = Duration.ofHours(1);
    private static final String REQUEST_KEY_PREFIX = "trade:order:create:request:";
    private static final String IDEMPOTENT_KEY_PREFIX = "trade:order:create:idempotent:";

    private final StringRedisTemplate stringRedisTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    /**
     * 秒杀订单只做受理与排队，真正建单交给消费者。
     */
    public OrderCreateVO acceptCreateRequest(Long userId, OrderCreateDTO request) {
        String idempotentKey = buildIdempotentKey(userId, request);
        String existingRequestId = stringRedisTemplate.opsForValue().get(idempotentKey);
        if (StringUtils.hasText(existingRequestId)) {
            OrderCreateVO existing = getRequestStatus(existingRequestId);
            return OrderCreateVO.builder()
                    .accepted(true)
                    .requestId(existingRequestId)
                    .requestStatus(existing.getRequestStatus())
                    .message(existing.getMessage())
                    .orderId(existing.getOrderId())
                    .orderNo(existing.getOrderNo())
                    .status(existing.getStatus())
                    .build();
        }

        String requestId = IdUtil.fastSimpleUUID();
        Boolean absent = stringRedisTemplate.opsForValue().setIfAbsent(idempotentKey, requestId, IDEMPOTENT_TTL);
        if (Boolean.FALSE.equals(absent)) {
            String retryRequestId = stringRedisTemplate.opsForValue().get(idempotentKey);
            if (StringUtils.hasText(retryRequestId)) {
                return getRequestStatus(retryRequestId);
            }
            throw TradeErrorCode.IDEMPOTENT_LOCK_FAILED.toException();
        }

        saveRequestStatus(OrderCreateVO.builder()
                .accepted(true)
                .requestId(requestId)
                .requestStatus(AsyncRequestStatus.PROCESSING.name())
                .message("秒杀订单已受理，正在排队创建")
                .build());

        TradeOrderCreateCommand command = new TradeOrderCreateCommand();
        command.setRequestId(requestId);
        command.setUserId(userId);
        command.setAppointmentId(request.getAppointmentId());
        command.setCouponId(request.getCouponId());
        command.setUserRemark(request.getUserRemark());
        rabbitTemplate.convertAndSend(TradeRabbitConfig.CREATE_EXCHANGE,
                TradeRabbitConfig.CREATE_ROUTING_KEY, writeAsJson(command));

        return getRequestStatus(requestId);
    }

    public OrderCreateVO getRequestStatus(String requestId) {
        String raw = stringRedisTemplate.opsForValue().get(requestKey(requestId));
        if (!StringUtils.hasText(raw)) {
            throw TradeErrorCode.CREATE_REQUEST_NOT_FOUND.toException();
        }
        try {
            return objectMapper.readValue(raw, OrderCreateVO.class);
        } catch (JsonProcessingException exception) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
    }

    /**
     * 建单成功后回填轮询结果。
     */
    public void markSuccess(String requestId, OrderCreateVO result) {
        saveRequestStatus(OrderCreateVO.builder()
                .accepted(true)
                .requestId(requestId)
                .requestStatus(AsyncRequestStatus.SUCCESS.name())
                .message("订单创建成功")
                .orderId(result.getOrderId())
                .orderNo(result.getOrderNo())
                .status(result.getStatus())
                .build());
    }

    /**
     * 建单失败后清理幂等占位，允许用户重新发起请求。
     */
    public void markFailed(Long userId, OrderCreateDTO request, String requestId, String message) {
        clearIdempotentKey(userId, request, requestId);
        saveRequestStatus(OrderCreateVO.builder()
                .accepted(true)
                .requestId(requestId)
                .requestStatus(AsyncRequestStatus.FAILED.name())
                .message(message)
                .build());
    }

    /**
     * 事务提交后发送延迟关单消息，TTL 使用消息级过期时间。
     */
    public void publishDelayedClose(Long orderId, LocalDateTime payDeadline) {
        long ttlMillis = Math.max(Duration.between(LocalDateTime.now(), payDeadline).toMillis(), 1000L);
        TradeOrderCloseCommand command = new TradeOrderCloseCommand();
        command.setOrderId(orderId);
        MessagePostProcessor ttlPostProcessor = message -> {
            message.getMessageProperties().setExpiration(String.valueOf(ttlMillis));
            return message;
        };
        rabbitTemplate.convertAndSend(TradeRabbitConfig.CLOSE_DELAY_EXCHANGE,
                TradeRabbitConfig.CLOSE_DELAY_ROUTING_KEY, writeAsJson(command), ttlPostProcessor);
    }

    public void clearIdempotentKey(Long userId, OrderCreateDTO request, String requestId) {
        String idempotentKey = buildIdempotentKey(userId, request);
        String current = stringRedisTemplate.opsForValue().get(idempotentKey);
        if (requestId.equals(current)) {
            stringRedisTemplate.delete(idempotentKey);
        }
    }

    private void saveRequestStatus(OrderCreateVO result) {
        stringRedisTemplate.opsForValue().set(requestKey(result.getRequestId()), writeAsJson(result), REQUEST_TTL);
    }

    private String writeAsJson(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
    }

    private String requestKey(String requestId) {
        return REQUEST_KEY_PREFIX + requestId;
    }

    private String buildIdempotentKey(Long userId, OrderCreateDTO request) {
        return IDEMPOTENT_KEY_PREFIX + userId + ":" + request.getAppointmentId() + ":" + (request.getCouponId() == null ? 0L : request.getCouponId());
    }
}
