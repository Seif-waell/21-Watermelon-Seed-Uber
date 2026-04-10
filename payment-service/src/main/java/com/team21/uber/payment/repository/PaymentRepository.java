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
    @Query(value = """
        SELECT * FROM payments
        WHERE created_at BETWEEN :start AND :end
        AND (:status IS NULL OR status = :status)
        ORDER BY created_at DESC
        """, nativeQuery = true)
    List<Payment> searchByStatusAndDateRange(
            @Param("status") String status,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);
}
