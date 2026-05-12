package com.team21.uber.payment.events;

import com.team21.uber.contracts.events.PaymentCompletedEvent;
import com.team21.uber.contracts.events.PaymentFailedEvent;
import com.team21.uber.contracts.events.PaymentInitiatedEvent;
import com.team21.uber.contracts.events.PaymentRefundedEvent;
import com.team21.uber.contracts.events.Topology;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class PaymentRabbitPublisher {

    private static final Logger log = LoggerFactory.getLogger(PaymentRabbitPublisher.class);
    private final RabbitTemplate rabbitTemplate;

    public PaymentRabbitPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishInitiated(PaymentInitiatedEvent e) { publishAfterCommit(Topology.RK_PAYMENT_INITIATED, e); }
    public void publishCompleted(PaymentCompletedEvent e) { publishAfterCommit(Topology.RK_PAYMENT_COMPLETED, e); }
    public void publishFailed(PaymentFailedEvent e)       { publishAfterCommit(Topology.RK_PAYMENT_FAILED, e); }
    public void publishRefunded(PaymentRefundedEvent e)   { publishAfterCommit(Topology.RK_PAYMENT_REFUNDED, e); }

    private void publishAfterCommit(String routingKey, Object payload) {
        String correlationId = MDC.get("correlationId");
        Runnable publish = () -> {
            try {
                rabbitTemplate.convertAndSend(Topology.PAYMENT_EVENTS, routingKey, payload, m -> {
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
