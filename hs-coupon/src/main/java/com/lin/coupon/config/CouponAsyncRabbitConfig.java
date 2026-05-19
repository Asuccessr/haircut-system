package com.lin.coupon.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 秒杀领券异步处理所需的 RabbitMQ 基础设施。
 */
@Configuration
public class CouponAsyncRabbitConfig {

    public static final String CLAIM_EXCHANGE = "coupon.claim.exchange";
    public static final String CLAIM_QUEUE = "coupon.claim.queue";
    public static final String CLAIM_ROUTING_KEY = "coupon.claim";

    @Bean
    public DirectExchange couponClaimExchange() {
        return new DirectExchange(CLAIM_EXCHANGE, true, false);
    }

    @Bean
    public Queue couponClaimQueue() {
        return new Queue(CLAIM_QUEUE, true);
    }

    @Bean
    public Binding couponClaimBinding(Queue couponClaimQueue, DirectExchange couponClaimExchange) {
        return BindingBuilder.bind(couponClaimQueue).to(couponClaimExchange).with(CLAIM_ROUTING_KEY);
    }
}
