package com.team21.uber.ride.repository;

import com.team21.uber.ride.model.Ride;
import com.team21.uber.ride.model.RideStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RideRepository extends JpaRepository<Ride, Long> {

    boolean existsByUserIdAndStatusIn(Long userId, java.util.List<RideStatus> statuses);

// ── S3-f5 ──────────────────────────────────────────

    @Query(value = "SELECT * FROM rides WHERE metadata ->> :key = :value", nativeQuery = true)
    List<Ride> findByMetadataField(@Param("key") String key, @Param("value") String value);

    @Modifying
    @Query(value = "UPDATE drivers SET status = 'AVAILABLE' WHERE id = :driverId", nativeQuery = true)
    void setDriverAvailable(@Param("driverId") Long driverId);

  
    @Modifying
    @Query(value = """
    INSERT INTO payments (ride_id, user_id, amount, method, status, transaction_details, created_at)
    VALUES (:rideId, :userId, :amount, 'CASH', 'PENDING', '{}', NOW())
    """, nativeQuery = true)
    void createPendingPayment(@Param("rideId") Long rideId,
                              @Param("userId") Long userId,
                              @Param("amount") Double amount);

}