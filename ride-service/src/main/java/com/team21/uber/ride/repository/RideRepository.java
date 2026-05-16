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

    // ── S3-F1 ──────────────────────────────────────────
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

    // ── S3-F3 ──────────────────────────────────────────
    // Surge pricing — reads only the local rides table (no cross-service call)
    @Query(value = """
    SELECT COUNT(*) FROM rides
    WHERE status IN ('REQUESTED', 'ACCEPTED', 'IN_PROGRESS')
    AND pickup_latitude  BETWEEN :latMin AND :latMax
    AND pickup_longitude BETWEEN :lonMin AND :lonMax
    """, nativeQuery = true)
    int countNearbyActiveRides(
            @Param("latMin") double latMin,
            @Param("latMax") double latMax,
            @Param("lonMin") double lonMin,
            @Param("lonMax") double lonMax
    );

    // ── S3-F5 ──────────────────────────────────────────
    @Query(value = "SELECT * FROM rides WHERE metadata ->> :key = :value", nativeQuery = true)
    List<Ride> findByMetadataField(@Param("key") String key, @Param("value") String value);

    // ── S3-F6 ──────────────────────────────────────────
    @Query(value = """
    SELECT
        COUNT(*)                                                              AS totalRides,
        COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END), 0)  AS completedRides,
        COALESCE(SUM(CASE WHEN status = 'CANCELLED' THEN 1 ELSE 0 END), 0)  AS cancelledRides,
        COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN fare ELSE 0 END), 0) AS totalRevenue,
        COALESCE(AVG(CASE WHEN status = 'COMPLETED' THEN fare END), 0)       AS averageFare
    FROM rides
    WHERE requested_at BETWEEN :startDate AND :endDate
    """, nativeQuery = true)
    List<Object[]> getRideAnalytics(@Param("startDate") LocalDateTime startDate,
                                    @Param("endDate") LocalDateTime endDate);

    // ── Cross-service SQL removed log ──────────────────
    // REMOVED (S3-F2):  findDriverStatusById      → Feign → driver-service
    // REMOVED (S3-F4):  setDriverAvailable        → driver-service consumes ride.completed
    // REMOVED (S3-F4):  createPendingPayment      → payment-service consumes ride.completed
    // REMOVED (S3-F7):  updateDriverStatus        → driver-service consumes ride.cancelled
    // REMOVED (S3-F11): findDriverNameById        → Feign → driver-service
    // REMOVED (S3-F11): findDriverVehicleTypeById → Feign → driver-service
    // REMOVED (S3-F12): findUserNameById          → Feign → user-service
}