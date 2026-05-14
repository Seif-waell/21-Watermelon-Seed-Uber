package com.team21.uber.payment.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PaymentEventConfig {

    public static final String EXCHANGE = "payment.events";
    public static final String SAGA_QUEUE = "payment.saga-listener";
    public static final String SAGA_DLQ = "payment.saga-listener.dlq";
    public static final String DLX = "payment.dead-letter";

    // ── Exchange ──────────────────────────────────────────────────────

    @Bean
    public TopicExchange paymentExchange() {
        return new TopicExchange(EXCHANGE);
    }

    // ── Dead Letter Exchange ──────────────────────────────────────────

    @Bean
    public DirectExchange paymentDeadLetterExchange() {
        return new DirectExchange(DLX);
    }

    // ── Dead Letter Queue ─────────────────────────────────────────────

    @Bean
    public Queue paymentSagaDlq() {
        return new Queue(SAGA_DLQ, true);
    }

    @Bean
    public Binding paymentSagaDlqBinding() {
        return BindingBuilder.bind(paymentSagaDlq())
                .to(paymentDeadLetterExchange())
                .with(SAGA_DLQ);
    }

    // ── Main Consumer Queue (with DLQ routing) ────────────────────────

    @Bean
    public Queue paymentSagaQueue() {
        return QueueBuilder.durable(SAGA_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX)
                .withArgument("x-dead-letter-routing-key", SAGA_DLQ)
                .build();
    }

    @Bean
    public Binding paymentSagaBinding() {
        return BindingBuilder.bind(paymentSagaQueue())
                .to(paymentExchange())
                .with("ride.completed");
    }

    // ── ride.cancelled binding ────────────────────────────────────────

    @Bean
    public Queue paymentCancelQueue() {
        return QueueBuilder.durable("payment.cancel-listener")
                .withArgument("x-dead-letter-exchange", DLX)
                .withArgument("x-dead-letter-routing-key", SAGA_DLQ)
                .build();
    }

    @Bean
    public Binding paymentCancelBinding() {
        return BindingBuilder.bind(paymentCancelQueue())
                .to(paymentExchange())
                .with("ride.cancelled");
    }
}