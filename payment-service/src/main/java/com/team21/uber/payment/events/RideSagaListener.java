package com.team21.uber.payment.events;

import com.team21.uber.contracts.events.PaymentInitiatedEvent;
import com.team21.uber.contracts.events.RideCancelledEvent;
import com.team21.uber.contracts.events.RideCompletedEvent;
import com.team21.uber.payment.model.Payment;
import com.team21.uber.payment.model.PaymentMethod;
import com.team21.uber.payment.model.PaymentStatus;
import com.team21.uber.payment.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * M3 §8 — payment-service consumer for ride.events.
 *
 *  - ride.completed  → create PENDING payment row + publish payment.initiated
 *  - ride.cancelled  → no-op (payment never reached PENDING in cancellation-before-completion flow)
 *
 * Idempotency: checks existing payment row before insert.
 */
@Component
public class RideSagaListener {

    private static final Logger log = LoggerFactory.getLogger(RideSagaListener.class);

    private final PaymentRepository paymentRepository;
    private final PaymentRabbitPublisher publisher;

    public RideSagaListener(PaymentRepository paymentRepository, PaymentRabbitPublisher publisher) {
        this.paymentRepository = paymentRepository;
        this.publisher = publisher;
    }

    @RabbitListener(queues = RabbitConfig.PAYMENT_RIDE_QUEUE)
    public void onRideEvent(Object event) {
        if (event instanceof RideCompletedEvent rc) {
            handleRideCompleted(rc);
        } else if (event instanceof RideCancelledEvent rx) {
            log.info("payment-service got ride.cancelled rideId={} reason={} — no-op (no payment created yet)",
                    rx.rideId(), rx.reason());
        } else {
            log.warn("payment-service got unexpected payload: {}", event == null ? "null" : event.getClass());
        }
    }

    @Transactional
    void handleRideCompleted(RideCompletedEvent rc) {
        if (rc.rideId() == null) return;
        if (paymentRepository.findByRideIdNative(rc.rideId()).isPresent()) {
            log.debug("payment row already exists for ride {}, skipping create", rc.rideId());
            return;
        }

        Payment p = new Payment();
        p.setRideId(rc.rideId());
        p.setUserId(rc.userId() == null ? 0L : rc.userId());
        p.setAmount(rc.fare() == null ? 0.0 : rc.fare());
        p.setMethod(PaymentMethod.CASH); // default; user can override later via process endpoint
        p.setStatus(PaymentStatus.PENDING);
        p.setCreatedAt(LocalDateTime.now());
        Payment saved = paymentRepository.save(p);

        publisher.publishInitiated(new PaymentInitiatedEvent(saved.getId(), saved.getRideId(), saved.getAmount()));
        log.info("payment.initiated published for paymentId={} rideId={} amount={}",
                saved.getId(), saved.getRideId(), saved.getAmount());
    }
}
