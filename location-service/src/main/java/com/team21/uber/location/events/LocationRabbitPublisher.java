package com.team21.uber.location.events;

import com.team21.uber.contracts.events.LocationTrackedEvent;
import com.team21.uber.contracts.events.Topology;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

// Publishes location.tracked events. When inside a tx, defers publish to afterCommit
// so a rolled-back location update never leaks an event. Falls through to immediate
// publish when no tx is active.
@Service
public class LocationRabbitPublisher {

    private static final Logger log = LoggerFactory.getLogger(LocationRabbitPublisher.class);
    private final RabbitTemplate rabbitTemplate;

    public LocationRabbitPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishTracked(LocationTrackedEvent e) {
        publishAfterCommit(Topology.RK_LOCATION_TRACKED, e);
    }

    private void publishAfterCommit(String routingKey, Object payload) {
        String correlationId = MDC.get("correlationId");
        Runnable publish = () -> {
            try {
                rabbitTemplate.convertAndSend(Topology.LOCATION_EVENTS, routingKey, payload, m -> {
                    if (correlationId != null) {
                        m.getMessageProperties().setHeader("X-Correlation-ID", correlationId);
                    }
                    return m;
                });
            } catch (Exception ex) {
                log.warn("RabbitMQ publish failed (rk={}): {}", routingKey, ex.toString());
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publish.run();
                }
            });
        } else {
            publish.run();
        }
    }
}
