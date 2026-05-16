package com.team21.uber.payment.messaging;

import com.team21.uber.contracts.events.PaymentCompletedEvent;
import com.team21.uber.contracts.events.PaymentFailedEvent;
import com.team21.uber.contracts.events.PaymentInitiatedEvent;
import com.team21.uber.contracts.events.PaymentRefundedEvent;
import com.team21.uber.payment.config.PaymentEventConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventPublisher.class);
    private final RabbitTemplate rabbitTemplate;

    public PaymentEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishPaymentInitiated(PaymentInitiatedEvent event) {
        publish("payment.initiated", event);
        log.info("Published payment.initiated for paymentId={}", event.paymentId());
    }

    public void publishPaymentCompleted(PaymentCompletedEvent event) {
        publish("payment.completed", event);
        log.info("Published payment.completed for paymentId={}", event.paymentId());
    }

    public void publishPaymentFailed(PaymentFailedEvent event) {
        publish("payment.failed", event);
        log.info("Published payment.failed for paymentId={}", event.paymentId());
    }

    public void publishPaymentRefunded(PaymentRefundedEvent event) {
        publish("payment.refunded", event);
        log.info("Published payment.refunded for paymentId={}", event.paymentId());
    }

    private void publish(String routingKey, Object event) {
        try {
            MDC.put("routingKey", routingKey);
            rabbitTemplate.convertAndSend(PaymentEventConfig.PAYMENT_EXCHANGE, routingKey, event);
        } finally {
            MDC.remove("routingKey");
        }
    }
}