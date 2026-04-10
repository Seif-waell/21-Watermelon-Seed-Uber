package com.team21.uber.payment.repository;

import com.team21.uber.payment.model.Payment;
import com.team21.uber.payment.model.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByRideId(Long rideId);
/// !!!!!!!!
    boolean existsByRideIdAndStatus(Long rideId, PaymentStatus status);
}
