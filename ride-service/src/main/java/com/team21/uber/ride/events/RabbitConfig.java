package com.team21.uber.ride.events;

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
 * M3 §2.7 — ride-service RabbitMQ topology.
 *
 * Publishes : ride.events — ride.placed, ride.completed, ride.cancelled
 * Consumes  : user.events (user.registered, user.deactivated — audit only)
 *             payment.events (payment.initiated/completed/failed/refunded — saga)
 */
@Configuration
public class RabbitConfig {

    public static final String RIDE_SAGA_FEEDBACK_QUEUE     = "ride.saga-feedback";
    public static final String RIDE_SAGA_FEEDBACK_QUEUE_DLQ = RIDE_SAGA_FEEDBACK_QUEUE + Topology.DLQ_SUFFIX;
    public static final String RIDE_EVENTS_DLX              = Topology.RIDE_EVENTS    + Topology.DLX_SUFFIX;
    public static final String PAYMENT_EVENTS_DLX           = Topology.PAYMENT_EVENTS + Topology.DLX_SUFFIX;
    public static final String USER_EVENTS_DLX              = Topology.USER_EVENTS    + Topology.DLX_SUFFIX;

    @Bean public TopicExchange rideEventsExchange() {
        return ExchangeBuilder.topicExchange(Topology.RIDE_EVENTS).durable(true).build();
    }
    @Bean public TopicExchange rideEventsDlx() {
        return ExchangeBuilder.topicExchange(RIDE_EVENTS_DLX).durable(true).build();
    }
    @Bean public TopicExchange paymentEventsExchange() {
        return ExchangeBuilder.topicExchange(Topology.PAYMENT_EVENTS).durable(true).build();
    }
    @Bean public TopicExchange paymentEventsDlx() {
        return ExchangeBuilder.topicExchange(PAYMENT_EVENTS_DLX).durable(true).build();
    }
    @Bean public TopicExchange userEventsExchange() {
        return ExchangeBuilder.topicExchange(Topology.USER_EVENTS).durable(true).build();
    }
    @Bean public TopicExchange userEventsDlx() {
        return ExchangeBuilder.topicExchange(USER_EVENTS_DLX).durable(true).build();
    }

    @Bean public Queue rideSagaFeedbackQueue() {
        return QueueBuilder.durable(RIDE_SAGA_FEEDBACK_QUEUE)
                .withArguments(Map.of(
                        "x-dead-letter-exchange",    PAYMENT_EVENTS_DLX,
                        "x-dead-letter-routing-key", RIDE_SAGA_FEEDBACK_QUEUE_DLQ))
                .build();
    }
    @Bean public Queue rideSagaFeedbackDlq() {
        return QueueBuilder.durable(RIDE_SAGA_FEEDBACK_QUEUE_DLQ).build();
    }
    @Bean public Binding bindPaymentInitiated() {
        return BindingBuilder.bind(rideSagaFeedbackQueue()).to(paymentEventsExchange()).with(Topology.RK_PAYMENT_INITIATED);
    }
    @Bean public Binding bindPaymentCompleted() {
        return BindingBuilder.bind(rideSagaFeedbackQueue()).to(paymentEventsExchange()).with(Topology.RK_PAYMENT_COMPLETED);
    }
    @Bean public Binding bindPaymentFailed() {
        return BindingBuilder.bind(rideSagaFeedbackQueue()).to(paymentEventsExchange()).with(Topology.RK_PAYMENT_FAILED);
    }
    @Bean public Binding bindPaymentRefunded() {
        return BindingBuilder.bind(rideSagaFeedbackQueue()).to(paymentEventsExchange()).with(Topology.RK_PAYMENT_REFUNDED);
    }
    @Bean public Binding bindUserRegistered() {
        return BindingBuilder.bind(rideSagaFeedbackQueue()).to(userEventsExchange()).with(Topology.RK_USER_REGISTERED);
    }
    @Bean public Binding bindUserDeactivated() {
        return BindingBuilder.bind(rideSagaFeedbackQueue()).to(userEventsExchange()).with(Topology.RK_USER_DEACTIVATED);
    }
    @Bean public Binding bindRideFeedbackDlq() {
        return BindingBuilder.bind(rideSagaFeedbackDlq()).to(paymentEventsDlx()).with(RIDE_SAGA_FEEDBACK_QUEUE_DLQ);
    }

    @Bean public MessageConverter jsonMessageConverter() { return new Jackson2JsonMessageConverter(); }

    @Bean public RabbitTemplate rabbitTemplate(ConnectionFactory cf, MessageConverter mc) {
        RabbitTemplate t = new RabbitTemplate(cf);
        t.setMessageConverter(mc);
        t.setExchange(Topology.RIDE_EVENTS);
        return t;
    }
}
