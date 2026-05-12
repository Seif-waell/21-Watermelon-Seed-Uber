package com.team21.uber.ride.events;

import com.team21.uber.contracts.events.PaymentCompletedEvent;
import com.team21.uber.contracts.events.PaymentFailedEvent;
import com.team21.uber.contracts.events.PaymentInitiatedEvent;
import com.team21.uber.contracts.events.PaymentRefundedEvent;
import com.team21.uber.contracts.events.RideCancelledEvent;
import com.team21.uber.contracts.events.UserDeactivatedEvent;
import com.team21.uber.contracts.events.UserRegisteredEvent;
import com.team21.uber.ride.model.Ride;
import com.team21.uber.ride.model.RideStatus;
import com.team21.uber.ride.repository.RideRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * M3 §3 / §8 — ride-service consumer for user + payment events.
 *
 * Saga flow:
 *  - payment.initiated → ride = PAYMENT_PENDING
 *  - payment.completed → ride = PAID
 *  - payment.failed    → ride = PAYMENT_FAILED, publish ride.cancelled (compensation)
 *  - payment.refunded  → ride = REFUNDED
 *
 * user.registered + user.deactivated are audit-only.
 *
 * Idempotency: each handler is state-checked.
 */
@Component
public class SagaFeedbackListener {

    private static final Logger log = LoggerFactory.getLogger(SagaFeedbackListener.class);

    private final RideRepository rideRepository;
    private final RideRabbitPublisher publisher;

    public SagaFeedbackListener(RideRepository rideRepository, RideRabbitPublisher publisher) {
        this.rideRepository = rideRepository;
        this.publisher = publisher;
    }

    @RabbitListener(queues = RabbitConfig.RIDE_SAGA_FEEDBACK_QUEUE)
    public void onEvent(Object event) {
        if (event instanceof PaymentInitiatedEvent e) {
            transition(e.rideId(), RideStatus.PAYMENT_PENDING, "payment.initiated");
        } else if (event instanceof PaymentCompletedEvent e) {
            transition(e.rideId(), RideStatus.PAID, "payment.completed");
        } else if (event instanceof PaymentFailedEvent e) {
            handlePaymentFailed(e);
        } else if (event instanceof PaymentRefundedEvent e) {
            transition(e.rideId(), RideStatus.REFUNDED, "payment.refunded");
        } else if (event instanceof UserRegisteredEvent e) {
            log.info("audit: user.registered userId={} email={} role={}", e.userId(), e.email(), e.role());
        } else if (event instanceof UserDeactivatedEvent e) {
            log.info("audit: user.deactivated userId={}", e.userId());
        } else {
            log.warn("ride saga listener got unexpected payload: {}", event == null ? "null" : event.getClass());
        }
    }

    @Transactional
    void transition(Long rideId, RideStatus newStatus, String trigger) {
        if (rideId == null) return;
        Optional<Ride> opt = rideRepository.findById(rideId);
        if (opt.isEmpty()) {
            log.warn("{} for unknown ride {}", trigger, rideId);
            return;
        }
        Ride r = opt.get();
        if (r.getStatus() == newStatus) {
            log.debug("{}: ride {} already {} — idempotent no-op", trigger, rideId, newStatus);
            return;
        }
        r.setStatus(newStatus);
        rideRepository.save(r);
        log.info("{}: ride {} → {}", trigger, rideId, newStatus);
    }

    @Transactional
    void handlePaymentFailed(PaymentFailedEvent e) {
        transition(e.rideId(), RideStatus.PAYMENT_FAILED, "payment.failed");

        // Compensation — publish ride.cancelled so user/driver/location consumers reverse their state.
        Ride r = rideRepository.findById(e.rideId()).orElse(null);
        if (r != null) {
            publisher.publishRideCancelled(new RideCancelledEvent(
                    r.getId(), r.getUserId(), r.getDriverId(),
                    "payment.failed: " + (e.reason() == null ? "unknown" : e.reason())));
        }
    }
}
