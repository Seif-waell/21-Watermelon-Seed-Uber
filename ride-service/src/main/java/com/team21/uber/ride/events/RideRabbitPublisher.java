package com.team21.uber.ride.events;

import com.team21.uber.contracts.events.RideCancelledEvent;
import com.team21.uber.contracts.events.RideCompletedEvent;
import com.team21.uber.contracts.events.RidePlacedEvent;
import com.team21.uber.contracts.events.Topology;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class RideRabbitPublisher {

    private static final Logger log = LoggerFactory.getLogger(RideRabbitPublisher.class);
    private final RabbitTemplate rabbitTemplate;

    public RideRabbitPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishRidePlaced(RidePlacedEvent e)    { publishAfterCommit(Topology.RK_RIDE_PLACED, e); }
    public void publishRideCompleted(RideCompletedEvent e) { publishAfterCommit(Topology.RK_RIDE_COMPLETED, e); }
    public void publishRideCancelled(RideCancelledEvent e) { publishAfterCommit(Topology.RK_RIDE_CANCELLED, e); }

    private void publishAfterCommit(String routingKey, Object payload) {
        String correlationId = MDC.get("correlationId");
        Runnable publish = () -> {
            try {
                rabbitTemplate.convertAndSend(Topology.RIDE_EVENTS, routingKey, payload, m -> {
                    if (correlationId != null) m.getMessageProperties().setHeader("X-Correlation-ID", correlationId);
                    return m;
                });
            } catch (Exception ex) {
                log.warn("RabbitMQ publish failed (rk={}): {}", routingKey, ex.toString());
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { publish.run(); }
            });
        } else {
            publish.run();
        }
    }
}
