package com.lin.hstrade.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/**
 * 交易异步建单与延迟关单所需的 RabbitMQ 基础设施。
 */
@Configuration
public class TradeRabbitConfig {

    public static final String CREATE_EXCHANGE = "trade.order.create.exchange";
    public static final String CREATE_QUEUE = "trade.order.create.queue";
    public static final String CREATE_ROUTING_KEY = "trade.order.create";

    public static final String CLOSE_DELAY_EXCHANGE = "trade.order.close.delay.exchange";
    public static final String CLOSE_DELAY_QUEUE = "trade.order.close.delay.queue";
    public static final String CLOSE_DELAY_ROUTING_KEY = "trade.order.close.delay";

    public static final String CLOSE_EXCHANGE = "trade.order.close.exchange";
    public static final String CLOSE_QUEUE = "trade.order.close.queue";
    public static final String CLOSE_ROUTING_KEY = "trade.order.close";

    @Bean
    public DirectExchange tradeOrderCreateExchange() {
        return new DirectExchange(CREATE_EXCHANGE, true, false);
    }

    @Bean
    public Queue tradeOrderCreateQueue() {
        return new Queue(CREATE_QUEUE, true);
    }

    @Bean
    public Binding tradeOrderCreateBinding(Queue tradeOrderCreateQueue, DirectExchange tradeOrderCreateExchange) {
        return BindingBuilder.bind(tradeOrderCreateQueue).to(tradeOrderCreateExchange).with(CREATE_ROUTING_KEY);
    }

    @Bean
    public DirectExchange tradeOrderCloseDelayExchange() {
        return new DirectExchange(CLOSE_DELAY_EXCHANGE, true, false);
    }

    @Bean
    public Queue tradeOrderCloseDelayQueue() {
        return new Queue(CLOSE_DELAY_QUEUE, true, false, false, Map.of(
                "x-dead-letter-exchange", CLOSE_EXCHANGE,
                "x-dead-letter-routing-key", CLOSE_ROUTING_KEY
        ));
    }

    @Bean
    public Binding tradeOrderCloseDelayBinding(Queue tradeOrderCloseDelayQueue, DirectExchange tradeOrderCloseDelayExchange) {
        return BindingBuilder.bind(tradeOrderCloseDelayQueue).to(tradeOrderCloseDelayExchange).with(CLOSE_DELAY_ROUTING_KEY);
    }

    @Bean
    public DirectExchange tradeOrderCloseExchange() {
        return new DirectExchange(CLOSE_EXCHANGE, true, false);
    }

    @Bean
    public Queue tradeOrderCloseQueue() {
        return new Queue(CLOSE_QUEUE, true);
    }

    @Bean
    public Binding tradeOrderCloseBinding(Queue tradeOrderCloseQueue, DirectExchange tradeOrderCloseExchange) {
        return BindingBuilder.bind(tradeOrderCloseQueue).to(tradeOrderCloseExchange).with(CLOSE_ROUTING_KEY);
    }
}
