package com.team21.uber.payment.config;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PaymentEventConfig {

    public static final String EXCHANGE = "payment.events";
    public static final String SAGA_QUEUE = "payment.saga-listener";
    public static final String SAGA_DLQ = "payment.saga-listener.dlq";
    public static final String DLX = "payment.dead-letter";

    // ── Message Converter ─────────────────────────────────────────────

    @Bean
    public MessageConverter jsonMessageConverter() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        return new Jackson2JsonMessageConverter(mapper);
    }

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

    // ── Main Consumer Queue ───────────────────────────────────────────

    @Bean
    public Queue paymentSagaQueue() {
        return QueueBuilder.durable(SAGA_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX)
                .withArgument("x-dead-letter-routing-key", SAGA_DLQ)
    @Bean
    public TopicExchange paymentEventsExchange() {
        return new TopicExchange("payment.events");
    }

    @Bean
    public TopicExchange rideEventsExchange() {
        return new TopicExchange("ride.events");
    }

    @Bean
    public DirectExchange paymentSagaDlx() {
        return new DirectExchange("payment.saga-listener.dlx");
    }

    @Bean
    public Queue paymentSagaDlq() {
        return QueueBuilder.durable("payment.saga-listener.dlq").build();
    }

    @Bean
    public Binding paymentSagaDlqBinding(Queue paymentSagaDlq,
                                         DirectExchange paymentSagaDlx) {
        return BindingBuilder.bind(paymentSagaDlq)
                .to(paymentSagaDlx)
                .with("payment.saga-listener.dlq");
    }

    @Bean
    public Queue paymentSagaQueue() {
        return QueueBuilder.durable("payment.saga-listener")
                .withArgument("x-dead-letter-exchange", "payment.saga-listener.dlx")
                .withArgument("x-dead-letter-routing-key", "payment.saga-listener.dlq")
                .build();
    }

    @Bean
    public Binding paymentSagaBinding() {
        return BindingBuilder.bind(paymentSagaQueue())
                .to(paymentExchange())
                .with("ride.completed");
    }

    // ── Cancel Queue ──────────────────────────────────────────────────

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
    public Binding bindRideCompleted(Queue paymentSagaQueue,
                                     TopicExchange rideEventsExchange) {
        return BindingBuilder.bind(paymentSagaQueue)
                .to(rideEventsExchange)
                .with("ride.completed");
    }

    @Bean
    public Binding bindRideCancelled(Queue paymentSagaQueue,
                                     TopicExchange rideEventsExchange) {
        return BindingBuilder.bind(paymentSagaQueue)
                .to(rideEventsExchange)
                .with("ride.cancelled");
    }
}