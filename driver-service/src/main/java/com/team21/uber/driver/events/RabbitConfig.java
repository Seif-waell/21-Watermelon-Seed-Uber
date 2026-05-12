package com.team21.uber.driver.events;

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
 * M3 §2.7 — driver-service RabbitMQ topology.
 *
 * Publishes : driver.events (TopicExchange) — driver.status-changed, driver.rated, driver.document.verified
 * Consumes  : ride.events RKs ride.placed, ride.completed, ride.cancelled
 */
@Configuration
public class RabbitConfig {

    public static final String DRIVER_RIDE_SAGA_QUEUE     = "driver.ride.saga-listener";
    public static final String DRIVER_RIDE_SAGA_QUEUE_DLQ = DRIVER_RIDE_SAGA_QUEUE + Topology.DLQ_SUFFIX;
    public static final String RIDE_EVENTS_DLX            = Topology.RIDE_EVENTS + Topology.DLX_SUFFIX;
    public static final String DRIVER_EVENTS_DLX          = Topology.DRIVER_EVENTS + Topology.DLX_SUFFIX;

    // Producer side
    @Bean public TopicExchange driverEventsExchange() {
        return ExchangeBuilder.topicExchange(Topology.DRIVER_EVENTS).durable(true).build();
    }
    @Bean public TopicExchange driverEventsDlx() {
        return ExchangeBuilder.topicExchange(DRIVER_EVENTS_DLX).durable(true).build();
    }

    // Consumer side
    @Bean public TopicExchange rideEventsExchange() {
        return ExchangeBuilder.topicExchange(Topology.RIDE_EVENTS).durable(true).build();
    }
    @Bean public TopicExchange rideEventsDlx() {
        return ExchangeBuilder.topicExchange(RIDE_EVENTS_DLX).durable(true).build();
    }
    @Bean public Queue driverRideSagaQueue() {
        return QueueBuilder.durable(DRIVER_RIDE_SAGA_QUEUE)
                .withArguments(Map.of(
                        "x-dead-letter-exchange",    RIDE_EVENTS_DLX,
                        "x-dead-letter-routing-key", DRIVER_RIDE_SAGA_QUEUE_DLQ))
                .build();
    }
    @Bean public Queue driverRideSagaDlq() {
        return QueueBuilder.durable(DRIVER_RIDE_SAGA_QUEUE_DLQ).build();
    }
    @Bean public Binding bindRidePlaced() {
        return BindingBuilder.bind(driverRideSagaQueue()).to(rideEventsExchange()).with(Topology.RK_RIDE_PLACED);
    }
    @Bean public Binding bindRideCompleted() {
        return BindingBuilder.bind(driverRideSagaQueue()).to(rideEventsExchange()).with(Topology.RK_RIDE_COMPLETED);
    }
    @Bean public Binding bindRideCancelled() {
        return BindingBuilder.bind(driverRideSagaQueue()).to(rideEventsExchange()).with(Topology.RK_RIDE_CANCELLED);
    }
    @Bean public Binding bindDriverRideDlq() {
        return BindingBuilder.bind(driverRideSagaDlq()).to(rideEventsDlx()).with(DRIVER_RIDE_SAGA_QUEUE_DLQ);
    }

    @Bean public MessageConverter jsonMessageConverter() { return new Jackson2JsonMessageConverter(); }

    @Bean public RabbitTemplate rabbitTemplate(ConnectionFactory cf, MessageConverter mc) {
        RabbitTemplate t = new RabbitTemplate(cf);
        t.setMessageConverter(mc);
        t.setExchange(Topology.DRIVER_EVENTS);
        return t;
    }
}
