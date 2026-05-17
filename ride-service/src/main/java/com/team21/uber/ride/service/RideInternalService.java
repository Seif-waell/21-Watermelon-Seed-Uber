package com.team21.uber.ride.service;

import com.team21.uber.ride.dto.DriverRideSummaryDTO;
import com.team21.uber.ride.dto.RideSummaryDTO;
import com.team21.uber.ride.model.RideStatus;
import com.team21.uber.ride.repository.RideRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Internal service exposing read-only aggregation endpoints
 * called by other microservices via Feign (S1, S2, S4, S5).
 *
 * No authentication is required on these paths because they are
 * called service-to-service behind the cluster network — never
 * directly from the API gateway.
 */
@Service
public class RideInternalService {

    private static final Logger log = LoggerFactory.getLogger(RideInternalService.class);

    private static final LocalDateTime FAR_PAST   = LocalDateTime.of(2000, 1, 1, 0, 0);
    private static final LocalDateTime FAR_FUTURE = LocalDateTime.of(2100, 1, 1, 0, 0);

    private final RideRepository rideRepository;

    public RideInternalService(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    // ══════════════════════════════════════════════════════════════
    //  User-facing internal endpoints (called by user-service / S1)
    // ══════════════════════════════════════════════════════════════

    /**
     * GET /api/rides/user/{userId}/summary
     * Called by S1-F3 (Get User Ride Summary).
     */
    public RideSummaryDTO getUserRideSummary(Long userId) {
        MDC.put("userId", userId.toString());
        log.info("Building ride summary for userId={}", userId);

        try {
            List<Object[]> rows = rideRepository.getUserRideSummary(userId);
            Object[] row = rows.get(0);

            long   total      = ((Number) row[0]).longValue();
            long   completed  = ((Number) row[1]).longValue();
            long   cancelled  = ((Number) row[2]).longValue();
            double totalSpent = ((Number) row[3]).doubleValue();
            double avgFare    = ((Number) row[4]).doubleValue();

            RideSummaryDTO dto = RideSummaryDTO.builder()
                    .userId(userId)
                    .totalRides(total)
                    .completedRides(completed)
                    .cancelledRides(cancelled)
                    .totalSpent(totalSpent)
                    .averageFare(avgFare)
                    .build();

            log.info("Ride summary built for userId={}: totalRides={}, completedRides={}",
                    userId, total, completed);
            return dto;

        } finally {
            MDC.remove("userId");
        }
    }

    /**
     * GET /api/rides/user/{userId}/active-count
     * Called by S1-F4 (Deactivate User Account) — blocks deactivation if > 0.
     *
     * Active statuses per spec §3: REQUESTED, ACCEPTED, IN_PROGRESS, COMPLETED, PAYMENT_PENDING
     */
    public long getActiveRideCountForUser(Long userId) {
        MDC.put("userId", userId.toString());
        log.info("Counting active rides for userId={}", userId);
        try {
            long count = rideRepository.countByUserIdAndStatusIn(
                    userId,
                    List.of(RideStatus.REQUESTED, RideStatus.ACCEPTED,
                            RideStatus.IN_PROGRESS, RideStatus.COMPLETED,
                            RideStatus.PAYMENT_PENDING)
            );
            log.info("Active ride count for userId={}: {}", userId, count);
            return count;
        } finally {
            MDC.remove("userId");
        }
    }

    /**
     * GET /api/rides/user/{userId}/completed-count
     * Called by S1-F9 (Find Users by Language Preference with Minimum Rides).
     *
     * Counts rides with status IN (COMPLETED, PAID) per spec §3.
     */
    public long getCompletedRideCountForUser(Long userId) {
        MDC.put("userId", userId.toString());
        log.info("Counting completed rides for userId={}", userId);
        try {
            long count = rideRepository.countByUserIdAndStatusIn(
                    userId,
                    List.of(RideStatus.COMPLETED, RideStatus.PAID)
            );
            log.info("Completed ride count for userId={}: {}", userId, count);
            return count;
        } finally {
            MDC.remove("userId");
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  Driver-facing internal endpoints (called by driver-service / S2)
    // ══════════════════════════════════════════════════════════════

    /**
     * GET /api/rides/driver/{driverId}/summary?startDate=&endDate=
     * Called by S2-F3 (Get Driver Earnings Summary) and S2-F12 (Dashboard).
     *
     * startDate / endDate are optional; pass null to get all-time stats.
     */
    public DriverRideSummaryDTO getDriverRideSummary(Long driverId,
                                                     String startDate,
                                                     String endDate) {
        MDC.put("driverId", driverId.toString());
        log.info("Building driver ride summary for driverId={}, startDate={}, endDate={}",
                driverId, startDate, endDate);
        try {
            LocalDateTime from = (startDate != null && !startDate.isBlank())
                    ? LocalDateTime.parse(startDate) : FAR_PAST;
            LocalDateTime to   = (endDate   != null && !endDate.isBlank())
                    ? LocalDateTime.parse(endDate)   : FAR_FUTURE;

            List<Object[]> rows = rideRepository.getDriverRideSummary(driverId, from, to);
            Object[] row = rows.get(0);

            long   totalRides    = ((Number) row[0]).longValue();
            double totalEarnings = ((Number) row[1]).doubleValue();
            double averageFare   = ((Number) row[2]).doubleValue();

            DriverRideSummaryDTO dto = DriverRideSummaryDTO.builder()
                    .driverId(driverId)
                    .totalRides(totalRides)
                    .totalEarnings(totalEarnings)
                    .averageFare(averageFare)
                    .build();

            log.info("Driver ride summary built for driverId={}: totalRides={}, totalEarnings={}",
                    driverId, totalRides, totalEarnings);
            return dto;

        } finally {
            MDC.remove("driverId");
        }
    }

    /**
     * GET /api/rides/driver/{driverId}/active-count
     * Called by S2-F4 (Update Driver Availability) — blocks OFFLINE if > 0.
     *
     * Active statuses per spec §5: ACCEPTED, IN_PROGRESS, COMPLETED, PAYMENT_PENDING
     */
    public long getActiveRideCountForDriver(Long driverId) {
        MDC.put("driverId", driverId.toString());
        log.info("Counting active rides for driverId={}", driverId);
        try {
            long count = rideRepository.countByDriverIdAndStatusIn(
                    driverId,
                    List.of(RideStatus.ACCEPTED, RideStatus.IN_PROGRESS,
                            RideStatus.COMPLETED, RideStatus.PAYMENT_PENDING)
            );
            log.info("Active ride count for driverId={}: {}", driverId, count);
            return count;
        } finally {
            MDC.remove("driverId");
        }
    }

    /**
     * GET /api/rides/driver/{driverId}/completed-count
     * Called by S2-F6 (Top Rated Drivers Report).
     */
    public long getCompletedRideCountForDriver(Long driverId) {
        MDC.put("driverId", driverId.toString());
        log.info("Counting completed rides for driverId={}", driverId);
        try {
            long count = rideRepository.countByDriverIdAndStatusIn(
                    driverId,
                    List.of(RideStatus.COMPLETED, RideStatus.PAID)
            );
            log.info("Completed ride count for driverId={}: {}", driverId, count);
            return count;
        } finally {
            MDC.remove("driverId");
        }
    }
}