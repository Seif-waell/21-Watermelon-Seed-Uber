package com.team21.uber.driver.events;

import com.team21.uber.contracts.events.DriverDocumentVerifiedEvent;
import com.team21.uber.contracts.events.DriverRatedEvent;
import com.team21.uber.contracts.events.DriverStatusChangedEvent;
import com.team21.uber.contracts.events.Topology;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class DriverRabbitPublisher {

    private static final Logger log = LoggerFactory.getLogger(DriverRabbitPublisher.class);
    private final RabbitTemplate rabbitTemplate;

    public DriverRabbitPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishStatusChanged(DriverStatusChangedEvent e) {
        publishAfterCommit(Topology.RK_DRIVER_STATUS, e);
    }

    public void publishRated(DriverRatedEvent e) {
        publishAfterCommit(Topology.RK_DRIVER_RATED, e);
    }

    public void publishDocumentVerified(DriverDocumentVerifiedEvent e) {
        publishAfterCommit(Topology.RK_DRIVER_DOC_VERIFIED, e);
    }

    private void publishAfterCommit(String routingKey, Object payload) {
        String correlationId = MDC.get("correlationId");
        Runnable publish = () -> {
            try {
                rabbitTemplate.convertAndSend(Topology.DRIVER_EVENTS, routingKey, payload, m -> {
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
