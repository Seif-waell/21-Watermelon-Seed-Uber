package com.team21.uber.user.events;

import com.team21.uber.contracts.events.Topology;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/**
 * M3 §2.7 — user-service RabbitMQ topology.
 *
 * Publishes  : user.events (TopicExchange) — RKs user.registered, user.deactivated
 * Consumes   : ride.events (RKs ride.completed, ride.cancelled) — to update local ride stats
 */
@Configuration
public class RabbitConfig {

    public static final String USER_RIDE_SAGA_QUEUE     = "user.ride.saga-listener";
    public static final String USER_RIDE_SAGA_QUEUE_DLQ = USER_RIDE_SAGA_QUEUE + Topology.DLQ_SUFFIX;
    public static final String RIDE_EVENTS_DLX          = Topology.RIDE_EVENTS + Topology.DLX_SUFFIX;
    public static final String USER_EVENTS_DLX          = Topology.USER_EVENTS + Topology.DLX_SUFFIX;

    // ── Producer side: user.events exchange (we publish to it) ────────
    @Bean public TopicExchange userEventsExchange() {
        return ExchangeBuilder.topicExchange(Topology.USER_EVENTS).durable(true).build();
    }
    @Bean public TopicExchange userEventsDlx() {
        return ExchangeBuilder.topicExchange(USER_EVENTS_DLX).durable(true).build();
    }

    // ── Consumer side: subscribe to ride.events ───────────────────────
    @Bean public TopicExchange rideEventsExchange() {
        return ExchangeBuilder.topicExchange(Topology.RIDE_EVENTS).durable(true).build();
    }
    @Bean public TopicExchange rideEventsDlx() {
        return ExchangeBuilder.topicExchange(RIDE_EVENTS_DLX).durable(true).build();
    }
    @Bean public Queue userRideSagaQueue() {
        return QueueBuilder.durable(USER_RIDE_SAGA_QUEUE)
                .withArguments(Map.of(
                        "x-dead-letter-exchange",     RIDE_EVENTS_DLX,
                        "x-dead-letter-routing-key",  USER_RIDE_SAGA_QUEUE_DLQ))
                .build();
    }
    @Bean public Queue userRideSagaDlq() {
        return QueueBuilder.durable(USER_RIDE_SAGA_QUEUE_DLQ).build();
    }
    @Bean public Binding userRideCompletedBinding() {
        return BindingBuilder.bind(userRideSagaQueue()).to(rideEventsExchange()).with(Topology.RK_RIDE_COMPLETED);
    }
    @Bean public Binding userRideCancelledBinding() {
        return BindingBuilder.bind(userRideSagaQueue()).to(rideEventsExchange()).with(Topology.RK_RIDE_CANCELLED);
    }
    @Bean public Binding userRideSagaDlqBinding() {
        return BindingBuilder.bind(userRideSagaDlq()).to(rideEventsDlx()).with(USER_RIDE_SAGA_QUEUE_DLQ);
    }

    // ── JSON serialization (record payloads) ──────────────────────────
    @Bean public MessageConverter jsonMessageConverter() { return new Jackson2JsonMessageConverter(); }

    @Bean public RabbitTemplate rabbitTemplate(ConnectionFactory cf, MessageConverter mc) {
        RabbitTemplate t = new RabbitTemplate(cf);
        t.setMessageConverter(mc);
        t.setExchange(Topology.USER_EVENTS);
        return t;
    }
}
