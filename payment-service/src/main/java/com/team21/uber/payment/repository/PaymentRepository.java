package com.team21.uber.payment.repository;

import com.team21.uber.payment.model.Payment;
import com.team21.uber.payment.model.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    @Query("SELECT p FROM Payment p " +
            "LEFT JOIN FETCH p.paymentCoupons pc " +
            "LEFT JOIN FETCH pc.coupon c " +
            "WHERE p.id = :id")
    Optional<Payment> findByIdWithCoupons(@Param("id") Long id);
}
