package com.team21.uber.user.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserEventConfig {

    // =========================================================
    // Exchanges
    // =========================================================

    // Producer exchange (events published by user-service)
    @Bean
    public TopicExchange userEventsExchange() {
        return new TopicExchange("user.events");
    }

    // Consumer exchange (events consumed from ride-service)
    @Bean
    public TopicExchange rideEventsExchange() {
        return new TopicExchange("ride.events");
    }

    // =========================================================
    // ride.completed Queue + DLQ
    // =========================================================

    @Bean
    public Queue userRideCompletedQueue() {
        return QueueBuilder.durable("user.ride.completed")
                .withArgument("x-dead-letter-exchange", "user.ride.completed.dlx")
                .withArgument("x-dead-letter-routing-key", "user.ride.completed.dlq")
                .build();
    }

    @Bean
    public Queue userRideCompletedDlq() {
        return QueueBuilder.durable("user.ride.completed.dlq")
                .build();
    }

    @Bean
    public DirectExchange userRideCompletedDlx() {
        return new DirectExchange("user.ride.completed.dlx");
    }

    @Bean
    public Binding rideCompletedBinding() {
        return BindingBuilder
                .bind(userRideCompletedQueue())
                .to(rideEventsExchange())
                .with("ride.completed");
    }

    @Bean
    public Binding userRideCompletedDlqBinding() {
        return BindingBuilder
                .bind(userRideCompletedDlq())
                .to(userRideCompletedDlx())
                .with("user.ride.completed.dlq");
    }

    // =========================================================
    // ride.cancelled Queue + DLQ
    // =========================================================

    @Bean
    public Queue userRideCancelledQueue() {
        return QueueBuilder.durable("user.ride.cancelled")
                .withArgument("x-dead-letter-exchange", "user.ride.cancelled.dlx")
                .withArgument("x-dead-letter-routing-key", "user.ride.cancelled.dlq")
                .build();
    }

    @Bean
    public Queue userRideCancelledDlq() {
        return QueueBuilder.durable("user.ride.cancelled.dlq")
                .build();
    }

    @Bean
    public DirectExchange userRideCancelledDlx() {
        return new DirectExchange("user.ride.cancelled.dlx");
    }

    @Bean
    public Binding rideCancelledBinding() {
        return BindingBuilder
                .bind(userRideCancelledQueue())
                .to(rideEventsExchange())
                .with("ride.cancelled");
    }

    @Bean
    public Binding userRideCancelledDlqBinding() {
        return BindingBuilder
                .bind(userRideCancelledDlq())
                .to(userRideCancelledDlx())
                .with("user.ride.cancelled.dlq");
    }
}