package com.team21.uber.ride.repository;



import com.team21.uber.ride.model.Ride;
import com.team21.uber.ride.model.RideStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;



@Repository
public interface RideRepository extends JpaRepository<Ride, Long> {
    // ── S3-f1 ──────────────────────────────────────────
    List<Ride> findByRequestedAtBetweenOrderByRequestedAtDesc(
            LocalDateTime startDate,
            LocalDateTime endDate
    );

    List<Ride> findByStatusAndRequestedAtBetweenOrderByRequestedAtDesc(
            RideStatus status,
            LocalDateTime startDate,
            LocalDateTime endDate
    );


    boolean existsByUserIdAndStatusIn(Long userId, java.util.List<RideStatus> statuses);



    // S3-F2: get driver status (cross-service native SQL)
    @Query(value = "SELECT status FROM drivers WHERE id = :driverId", nativeQuery = true)
    String findDriverStatusById(@Param("driverId") Long driverId);

    // S3-F2: update driver status (cross-service native SQL)
    @Modifying
    @Transactional
    @Query(value = "UPDATE drivers SET status = :status WHERE id = :driverId", nativeQuery = true)
    void updateDriverStatus(@Param("driverId") Long driverId,
                            @Param("status") String status);

    // S3-F3: count nearby active rides for surge pricing
    @Query(value = """
    SELECT COUNT(*) FROM rides
    WHERE status IN ('REQUESTED', 'ACCEPTED', 'IN_PROGRESS')
    AND pickup_latitude BETWEEN :latMin AND :latMax
    AND pickup_longitude BETWEEN :lonMin AND :lonMax
    """, nativeQuery = true)
    int countNearbyActiveRides(
            @Param("latMin") double latMin,
            @Param("latMax") double latMax,
            @Param("lonMin") double lonMin,
            @Param("lonMax") double lonMax
    );

    // ── S3-f4 ──────────────────────────────────────────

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

    // ── S3-f5 ──────────────────────────────────────────

    @Query(value = "SELECT * FROM rides WHERE metadata ->> :key = :value", nativeQuery = true)
    List<Ride> findByMetadataField(@Param("key") String key, @Param("value") String value);


    // ── S3-f6 ──────────────────────────────────────────
    @Query(value = """
    SELECT
        COUNT(*) AS totalRides,
        COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END), 0) AS completedRides,
        COALESCE(SUM(CASE WHEN status = 'CANCELLED' THEN 1 ELSE 0 END), 0) AS cancelledRides,
        COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN fare ELSE 0 END), 0) AS totalRevenue,
        COALESCE(AVG(CASE WHEN status = 'COMPLETED' THEN fare END), 0) AS averageFare
    FROM rides
    WHERE requested_at BETWEEN :startDate AND :endDate
    """, nativeQuery = true)
    List<Object[]> getRideAnalytics(@Param("startDate") LocalDateTime startDate,
                                    @Param("endDate") LocalDateTime endDate);
    //S3-F7
    @Modifying
    @Query(value = "UPDATE drivers SET status = 'AVAILABLE' WHERE id = :driverId", nativeQuery = true)
    void updateDriverStatusToAvailable(@Param("driverId") Long driverId);

    // S3-F11: cross-service native SQL — look up user name
    @Query(value = "SELECT name FROM users WHERE id = :userId", nativeQuery = true)
    String findUserNameById(@Param("userId") Long userId);

    // S3-F11: cross-service native SQL — look up driver name
    @Query(value = "SELECT name FROM drivers WHERE id = :driverId", nativeQuery = true)
    String findDriverNameById(@Param("driverId") Long driverId);

    // S3-F11: cross-service native SQL — look up driver vehicleType from JSONB
    @Query(value = "SELECT vehicle_details->>'vehicleType' FROM drivers WHERE id = :driverId", nativeQuery = true)
    String findDriverVehicleTypeById(@Param("driverId") Long driverId);

    // ────────────────────── M3 internal endpoints ──────────────────────
    // Spec §5 — called by Feign from S1, S2 after DB isolation.

    /**
     * S1-F3 user ride summary aggregate.
     * Columns: totalRides, completedRides, cancelledRides, totalSpent, averageFare.
     * totalSpent uses local rides.fare (M3 §3 S3-F10 — payment.amount lives in payment-postgres).
     */
    @Query(value = """
    SELECT
        COUNT(*) AS totalRides,
        COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END), 0) AS completedRides,
        COALESCE(SUM(CASE WHEN status = 'CANCELLED' THEN 1 ELSE 0 END), 0) AS cancelledRides,
        COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN fare ELSE 0 END), 0) AS totalSpent,
        COALESCE(AVG(CASE WHEN status = 'COMPLETED' THEN fare END), 0) AS averageFare
    FROM rides
    WHERE user_id = :userId
    """, nativeQuery = true)
    List<Object[]> getUserRideSummary(@Param("userId") Long userId);

    /**
     * S1-F4 active-count: blocks user deactivation when rides are mid-flight.
     * Per spec §5 ride-service definition: REQUESTED, ACCEPTED, IN_PROGRESS, COMPLETED, PAYMENT_PENDING.
     * (PAID and CANCELLED do not block — payment settled / aborted.)
     */
    @Query(value = """
    SELECT COUNT(*) FROM rides
    WHERE user_id = :userId
    AND status IN ('REQUESTED', 'ACCEPTED', 'IN_PROGRESS', 'COMPLETED', 'PAYMENT_PENDING')
    """, nativeQuery = true)
    int countActiveRidesByUserId(@Param("userId") Long userId);

    /**
     * S1-F9 completed-count: per spec §5 — COMPLETED + PAID both count toward "completed".
     */
    @Query(value = """
    SELECT COUNT(*) FROM rides
    WHERE user_id = :userId
    AND status IN ('COMPLETED', 'PAID')
    """, nativeQuery = true)
    long countCompletedRidesByUserId(@Param("userId") Long userId);

    /**
     * S2-F3, S2-F12 driver ride summary aggregate.
     * Columns: totalRides, totalEarnings, averageFare.
     * Optional date window; null bounds mean "no filter" on that side.
     */
    @Query(value = """
    SELECT
        COUNT(*) AS totalRides,
        COALESCE(SUM(fare), 0) AS totalEarnings,
        COALESCE(AVG(fare), 0) AS averageFare
    FROM rides
    WHERE driver_id = :driverId
      AND status = 'COMPLETED'
      AND (CAST(:startDate AS timestamp) IS NULL OR completed_at >= CAST(:startDate AS timestamp))
      AND (CAST(:endDate AS timestamp)   IS NULL OR completed_at <= CAST(:endDate AS timestamp))
    """, nativeQuery = true)
    List<Object[]> getDriverRideSummary(@Param("driverId") Long driverId,
                                        @Param("startDate") LocalDateTime startDate,
                                        @Param("endDate") LocalDateTime endDate);

    /**
     * S2-F4 active-count: blocks driver OFFLINE transition.
     * Per spec §5: ACCEPTED, IN_PROGRESS, COMPLETED, PAYMENT_PENDING block.
     */
    @Query(value = """
    SELECT COUNT(*) FROM rides
    WHERE driver_id = :driverId
    AND status IN ('ACCEPTED', 'IN_PROGRESS', 'COMPLETED', 'PAYMENT_PENDING')
    """, nativeQuery = true)
    int countActiveRidesByDriverId(@Param("driverId") Long driverId);

    /**
     * S2-F6 driver completed-count for top-rated report.
     */
    @Query(value = """
    SELECT COUNT(*) FROM rides
    WHERE driver_id = :driverId
    AND status IN ('COMPLETED', 'PAID')
    """, nativeQuery = true)
    long countCompletedRidesByDriverId(@Param("driverId") Long driverId);

}

