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

    @Query(value = """
        SELECT method, COUNT(*) as count, SUM(amount) as total
        FROM payments
        WHERE user_id = :userId AND status = 'COMPLETED'
        GROUP BY method
        """, nativeQuery = true)
    List<Object[]> getCompletedPaymentsByMethod(@Param("userId") Long userId);

    Optional<Payment> findByRideIdAndStatus(Long rideId, PaymentStatus status);

    Optional<Payment> findByRideId(Long rideId);

    @Query(value = """
        SELECT
          COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN amount ELSE 0 END), 0) AS totalRevenue,
          COUNT(CASE WHEN status = 'COMPLETED' THEN 1 END) AS totalTransactions,
          COALESCE(SUM(CASE WHEN status = 'REFUNDED' THEN amount ELSE 0 END), 0) AS refundedAmount,
          COUNT(CASE WHEN status = 'REFUNDED' THEN 1 END) AS refundCount
        FROM payments
        WHERE created_at BETWEEN :start AND :end
        """, nativeQuery = true)
    Object[] getRevenueReport(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);
}
