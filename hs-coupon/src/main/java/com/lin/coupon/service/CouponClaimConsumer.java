package com.lin.coupon.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lin.coupon.config.CouponAsyncRabbitConfig;
import com.lin.coupon.domain.dto.internal.CouponSeckillClaimCommand;
import com.lin.coupon.domain.po.UserCoupon;
import com.lin.coupon.exception.CouponBizException;
import com.lin.coupon.service.impl.UserCouponServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 秒杀领券消费者。
 * 真正的数据库写入和日志记录都在这里完成。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CouponClaimConsumer {

    private final ObjectMapper objectMapper;
    private final CouponClaimAsyncService asyncService;
    private final UserCouponServiceImpl userCouponService;

    @RabbitListener(queues = CouponAsyncRabbitConfig.CLAIM_QUEUE)
    public void consume(String payload) {
        CouponSeckillClaimCommand command = readCommand(payload);
        try {
            UserCoupon coupon = userCouponService.processSeckillClaim(command);
            asyncService.markSuccess(command.getRequestId(), coupon.getId());
        } catch (CouponBizException exception) {
            log.warn("秒杀领券处理失败，requestId={}, templateId={}, userId={}",
                    command.getRequestId(), command.getTemplateId(), command.getUserId(), exception);
            asyncService.markFailed(command.getRequestId(), command.getTemplateId(),
                    command.getUserId(), exception.getMessage());
        } catch (RuntimeException exception) {
            log.error("秒杀领券处理异常，requestId={}, templateId={}, userId={}",
                    command.getRequestId(), command.getTemplateId(), command.getUserId(), exception);
            asyncService.markFailed(command.getRequestId(), command.getTemplateId(),
                    command.getUserId(), "系统繁忙，请稍后重试");
        }
    }

    private CouponSeckillClaimCommand readCommand(String payload) {
        try {
            return objectMapper.readValue(payload, CouponSeckillClaimCommand.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("秒杀领券消息格式不合法", exception);
        }
    }
}
