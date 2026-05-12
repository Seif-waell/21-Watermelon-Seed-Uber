package com.team21.uber.user.events;

import com.team21.uber.contracts.events.Topology;
import com.team21.uber.contracts.events.UserDeactivatedEvent;
import com.team21.uber.contracts.events.UserRegisteredEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * M3 §2.11 publish-after-commit. Each publish() registers a synchronization that fires
 * AFTER the surrounding @Transactional commits — if the commit fails, no message goes out.
 */
@Service
public class UserRabbitPublisher {

    private static final Logger log = LoggerFactory.getLogger(UserRabbitPublisher.class);
    private final RabbitTemplate rabbitTemplate;

    public UserRabbitPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishUserRegistered(UserRegisteredEvent event) {
        publishAfterCommit(Topology.RK_USER_REGISTERED, event);
    }

    public void publishUserDeactivated(UserDeactivatedEvent event) {
        publishAfterCommit(Topology.RK_USER_DEACTIVATED, event);
    }

    private void publishAfterCommit(String routingKey, Object payload) {
        String correlationId = MDC.get("correlationId");
        Runnable publish = () -> {
            try {
                rabbitTemplate.convertAndSend(Topology.USER_EVENTS, routingKey, payload, m -> {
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
