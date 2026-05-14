package com.team21.uber.payment.messaging;

import com.team21.uber.contracts.events.RideCancelledEvent;
import com.team21.uber.contracts.events.RideCompletedEvent;
import com.team21.uber.payment.config.PaymentEventConfig;
import com.team21.uber.payment.model.Payment;
import com.team21.uber.payment.model.PaymentStatus;
import com.team21.uber.payment.repository.PaymentRepository;
import com.team21.uber.payment.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Optional;

@Component
public class RideEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(RideEventConsumer.class);
    private final PaymentRepository paymentRepository;
    private final PaymentEventPublisher publisher;

    public RideEventConsumer(PaymentRepository paymentRepository,
                             PaymentEventPublisher publisher) {
        this.paymentRepository = paymentRepository;
        this.publisher = publisher;
    }

    // ── ride.completed → create PENDING payment ───────────────────────

    @RabbitListener(queues = PaymentEventConfig.SAGA_QUEUE)
    public void onRideCompleted(RideCompletedEvent event) {
        try {
            MDC.put("rideId", event.rideId().toString());
            MDC.put("userId", event.userId().toString());
            MDC.put("routingKey", "ride.completed");
            log.info("Consuming ride.completed for rideId={}", event.rideId());

            // Idempotency: check if a payment already exists for this ride
            Optional<Payment> existing = paymentRepository.findByRideIdNative(event.rideId());
            if (existing.isPresent() && existing.get().getStatus() != PaymentStatus.PENDING) {
                log.info("Payment already exists for rideId={} with status={} — skipping",
                        event.rideId(), existing.get().getStatus());
                return;
            }

            // Create PENDING payment
            Payment payment = new Payment();
            payment.setRideId(event.rideId());
            payment.setUserId(event.userId());
            payment.setAmount(event.fare() != null ? event.fare() : 0.0);
            payment.setStatus(PaymentStatus.PENDING);
            payment.setCreatedAt(LocalDateTime.now());
            payment.setTransactionDetails(new HashMap<>());

            Payment saved = paymentRepository.save(payment);

            // Publish payment.initiated
            publisher.publishPaymentInitiated(
                    new com.team21.uber.contracts.events.PaymentInitiatedEvent(
                            saved.getId(), event.rideId(), saved.getAmount()));

            log.info("Processed ride.completed: created PENDING paymentId={} for rideId={}",
                    saved.getId(), event.rideId());
        } catch (Exception e) {
            log.error("Failed to process ride.completed for rideId={}: {}", event.rideId(), e.getMessage());
            throw e; // Let Spring retry + DLQ
        } finally {
            MDC.remove("rideId");
            MDC.remove("userId");
            MDC.remove("routingKey");
        }
    }

    // ── ride.cancelled → refund payment ───────────────────────────────

    @RabbitListener(queues = "payment.cancel-listener")
    public void onRideCancelled(RideCancelledEvent event) {
        try {
            MDC.put("rideId", event.rideId().toString());
            MDC.put("routingKey", "ride.cancelled");
            log.info("Consuming ride.cancelled for rideId={}", event.rideId());

            // Find existing payment for this ride
            Optional<Payment> existing = paymentRepository.findByRideIdNative(event.rideId());
            if (existing.isEmpty()) {
                log.info("No payment found for rideId={} — skipping refund", event.rideId());
                return;
            }

            Payment payment = existing.get();

            // Idempotency: only refund PENDING or COMPLETED payments
            if (payment.getStatus() != PaymentStatus.PENDING
                    && payment.getStatus() != PaymentStatus.COMPLETED) {
                log.info("Payment {} already in status={} — skipping refund", payment.getId(), payment.getStatus());
                return;
            }

            double refundAmount = payment.getAmount();
            payment.setStatus(PaymentStatus.REFUNDED);

            var details = payment.getTransactionDetails();
            if (details == null) details = new HashMap<>();
            details.put("refundReason", "ride_cancelled");
            details.put("refundedAt", LocalDateTime.now().toString());
            details.put("refundAmount", refundAmount);
            payment.setTransactionDetails(details);

            paymentRepository.save(payment);

            // Publish payment.refunded
            publisher.publishPaymentRefunded(
                    new com.team21.uber.contracts.events.PaymentRefundedEvent(
                            payment.getId(), event.rideId(), refundAmount));

            log.info("Processed ride.cancelled: refunded paymentId={} amount={}", payment.getId(), refundAmount);
        } catch (Exception e) {
            log.error("Failed to process ride.cancelled for rideId={}: {}", event.rideId(), e.getMessage());
            throw e;
        } finally {
            MDC.remove("rideId");
            MDC.remove("routingKey");
        }
    }
}