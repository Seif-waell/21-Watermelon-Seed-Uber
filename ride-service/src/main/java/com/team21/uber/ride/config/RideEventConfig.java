package com.team21.uber.ride.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ topology for the ride-service.
 *
 * Producer side:
 *   - {@code ride.events} TopicExchange — used by RideEventPublisher to fan
 *     out ride.placed (S3-F2), ride.completed (S3-F4), ride.cancelled (S3-F7
 *     and the payment.failed compensation cascade).
 *
 * Consumer side (added in this slice — S3-payment-consumers):
 *   - {@code payment.events} TopicExchange — declared by payment-service.
 *     Re-declared here so the binding can resolve at startup; Spring AMQP
 *     deduplicates exchange declarations by name.
 *   - {@code ride.saga-feedback} Queue with DLX/DLQ — bound to
 *     payment.events with the four routing keys: payment.initiated,
 *     payment.completed, payment.failed, payment.refunded.
 *
 * Both sides use the JSON message converter declared in {@code RabbitMQConfig}.
 */
@Configuration
public class RideEventConfig {

    // ── Exchange names ────────────────────────────────────────────────────────
    public static final String RIDE_EVENTS_EXCHANGE    = "ride.events";
    public static final String PAYMENT_EVENTS_EXCHANGE = "payment.events";

    // ── Queue / DLQ names ─────────────────────────────────────────────────────
    public static final String RIDE_SAGA_FEEDBACK_QUEUE = "ride.saga-feedback";
    public static final String RIDE_SAGA_FEEDBACK_DLX   = "ride.saga-feedback.dlx";
    public static final String RIDE_SAGA_FEEDBACK_DLQ   = "ride.saga-feedback.dlq";

    // ── Routing keys ──────────────────────────────────────────────────────────
    public static final String ROUTING_RIDE_PLACED       = "ride.placed";
    public static final String ROUTING_RIDE_COMPLETED    = "ride.completed";
    public static final String ROUTING_RIDE_CANCELLED    = "ride.cancelled";
    public static final String ROUTING_PAYMENT_INITIATED = "payment.initiated";
    public static final String ROUTING_PAYMENT_COMPLETED = "payment.completed";
    public static final String ROUTING_PAYMENT_FAILED    = "payment.failed";
    public static final String ROUTING_PAYMENT_REFUNDED  = "payment.refunded";

    // ──────────────────────────────────────────────────────────────────────────
    // Exchanges
    // ──────────────────────────────────────────────────────────────────────────

    /** Producer-side: ride-service publishes ride.placed / completed / cancelled here. */
    @Bean
    public TopicExchange rideEventsExchange() {
        return ExchangeBuilder.topicExchange(RIDE_EVENTS_EXCHANGE).durable(true).build();
    }

    /**
     * Consumer-side reference to the payment-service-owned exchange.
     * Declaring it here is idempotent; payment-service is the canonical owner.
     */
    @Bean
    public TopicExchange paymentEventsExchange() {
        return ExchangeBuilder.topicExchange(PAYMENT_EVENTS_EXCHANGE).durable(true).build();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Dead-letter exchange and queue
    // ──────────────────────────────────────────────────────────────────────────

    @Bean
    public DirectExchange rideSagaFeedbackDlx() {
        return ExchangeBuilder.directExchange(RIDE_SAGA_FEEDBACK_DLX).durable(true).build();
    }

    @Bean
    public Queue rideSagaFeedbackDlq() {
        return QueueBuilder.durable(RIDE_SAGA_FEEDBACK_DLQ).build();
    }

    @Bean
    public Binding rideSagaFeedbackDlqBinding() {
        return BindingBuilder
                .bind(rideSagaFeedbackDlq())
                .to(rideSagaFeedbackDlx())
                .with(RIDE_SAGA_FEEDBACK_DLQ);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Main saga-feedback queue
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Durable queue consuming payment events. Messages that cannot be processed
     * (poison, deserialization failure, unhandled exception) are routed to the
     * DLX/DLQ via the x-dead-letter-* arguments below.
     */
    @Bean
    public Queue rideSagaFeedbackQueue() {
        return QueueBuilder.durable(RIDE_SAGA_FEEDBACK_QUEUE)
                .withArgument("x-dead-letter-exchange", RIDE_SAGA_FEEDBACK_DLX)
                .withArgument("x-dead-letter-routing-key", RIDE_SAGA_FEEDBACK_DLQ)
                .build();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Bindings: ride.saga-feedback ← payment.events × 4 routing keys
    // ──────────────────────────────────────────────────────────────────────────

    @Bean
    public Binding paymentInitiatedBinding() {
        return BindingBuilder.bind(rideSagaFeedbackQueue())
                .to(paymentEventsExchange()).with(ROUTING_PAYMENT_INITIATED);
    }

    @Bean
    public Binding paymentCompletedBinding() {
        return BindingBuilder.bind(rideSagaFeedbackQueue())
                .to(paymentEventsExchange()).with(ROUTING_PAYMENT_COMPLETED);
    }

    @Bean
    public Binding paymentFailedBinding() {
        return BindingBuilder.bind(rideSagaFeedbackQueue())
                .to(paymentEventsExchange()).with(ROUTING_PAYMENT_FAILED);
    }

    @Bean
    public Binding paymentRefundedBinding() {
        return BindingBuilder.bind(rideSagaFeedbackQueue())
                .to(paymentEventsExchange()).with(ROUTING_PAYMENT_REFUNDED);
    }
}