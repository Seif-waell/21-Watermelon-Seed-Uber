package com.team21.uber.user.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserEventConfig {

    // Exchange this service publishes to
    public static final String USER_EVENTS_EXCHANGE = "user.events";

    // Queue this service consumes from (ride saga feedback)
    public static final String RIDE_SAGA_QUEUE     = "user.ride.saga-listener";
    public static final String RIDE_SAGA_DLQ       = "user.ride.saga-listener.dlq";
    private static final String RIDE_SAGA_DLX      = "user.ride.saga-listener.dlx";

    // The exchange ride-service publishes to (Spring deduplicates if declared elsewhere too)
    public static final String RIDE_EVENTS_EXCHANGE = "ride.events";

    // ── Publisher side: just declare the exchange ──────────────────────────────
    @Bean
    public TopicExchange userEventsExchange() {
        return new TopicExchange(USER_EVENTS_EXCHANGE, true, false);
    }

    // ── Consumer side: DLX + DLQ + main queue + bindings ──────────────────────
    @Bean
    public TopicExchange rideEventsExchange() {
        return new TopicExchange(RIDE_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange rideSagaDlx() {
        return new TopicExchange(RIDE_SAGA_DLX, true, false);
    }

    @Bean
    public Queue rideSagaDlq() {
        return QueueBuilder.durable(RIDE_SAGA_DLQ).build();
    }

    @Bean
    public Queue rideSagaQueue() {
        // Wire DLX so failed messages auto-route to DLQ after max-attempts (§2.7)
        return QueueBuilder.durable(RIDE_SAGA_QUEUE)
                .withArgument("x-dead-letter-exchange", RIDE_SAGA_DLX)
                .withArgument("x-dead-letter-routing-key", RIDE_SAGA_DLQ)
                .build();
    }

    @Bean
    public Binding rideCompletedBinding() {
        return BindingBuilder.bind(rideSagaQueue())
                .to(rideEventsExchange()).with("ride.completed");
    }

    @Bean
    public Binding rideCancelledBinding() {
        return BindingBuilder.bind(rideSagaQueue())
                .to(rideEventsExchange()).with("ride.cancelled");
    }
}