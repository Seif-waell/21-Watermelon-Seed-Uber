package com.team21.uber.payment.events;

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
 * M3 §2.7 — payment-service RabbitMQ topology.
 *
 * Publishes : payment.events — payment.initiated, payment.completed, payment.failed, payment.refunded
 * Consumes  : ride.events RKs ride.completed, ride.cancelled
 */
@Configuration
public class RabbitConfig {

    public static final String PAYMENT_RIDE_QUEUE     = "payment.ride.saga-listener";
    public static final String PAYMENT_RIDE_QUEUE_DLQ = PAYMENT_RIDE_QUEUE + Topology.DLQ_SUFFIX;
    public static final String PAYMENT_EVENTS_DLX     = Topology.PAYMENT_EVENTS + Topology.DLX_SUFFIX;
    public static final String RIDE_EVENTS_DLX        = Topology.RIDE_EVENTS    + Topology.DLX_SUFFIX;

    @Bean public TopicExchange paymentEventsExchange() {
        return ExchangeBuilder.topicExchange(Topology.PAYMENT_EVENTS).durable(true).build();
    }
    @Bean public TopicExchange paymentEventsDlx() {
        return ExchangeBuilder.topicExchange(PAYMENT_EVENTS_DLX).durable(true).build();
    }
    @Bean public TopicExchange rideEventsExchange() {
        return ExchangeBuilder.topicExchange(Topology.RIDE_EVENTS).durable(true).build();
    }
    @Bean public TopicExchange rideEventsDlx() {
        return ExchangeBuilder.topicExchange(RIDE_EVENTS_DLX).durable(true).build();
    }

    @Bean public Queue paymentRideQueue() {
        return QueueBuilder.durable(PAYMENT_RIDE_QUEUE)
                .withArguments(Map.of(
                        "x-dead-letter-exchange",    RIDE_EVENTS_DLX,
                        "x-dead-letter-routing-key", PAYMENT_RIDE_QUEUE_DLQ))
                .build();
    }
    @Bean public Queue paymentRideDlq() {
        return QueueBuilder.durable(PAYMENT_RIDE_QUEUE_DLQ).build();
    }
    @Bean public Binding bindRideCompletedP() {
        return BindingBuilder.bind(paymentRideQueue()).to(rideEventsExchange()).with(Topology.RK_RIDE_COMPLETED);
    }
    @Bean public Binding bindRideCancelledP() {
        return BindingBuilder.bind(paymentRideQueue()).to(rideEventsExchange()).with(Topology.RK_RIDE_CANCELLED);
    }
    @Bean public Binding bindPaymentRideDlq() {
        return BindingBuilder.bind(paymentRideDlq()).to(rideEventsDlx()).with(PAYMENT_RIDE_QUEUE_DLQ);
    }

    @Bean public MessageConverter jsonMessageConverter() { return new Jackson2JsonMessageConverter(); }

    @Bean public RabbitTemplate rabbitTemplate(ConnectionFactory cf, MessageConverter mc) {
        RabbitTemplate t = new RabbitTemplate(cf);
        t.setMessageConverter(mc);
        t.setExchange(Topology.PAYMENT_EVENTS);
        return t;
    }
}
