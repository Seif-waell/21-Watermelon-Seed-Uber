package com.team21.uber.ride.controller;

import com.team21.uber.ride.dto.DriverRideSummaryDTO;
import com.team21.uber.ride.dto.RideSummaryDTO;
import com.team21.uber.ride.service.RideInternalService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Internal endpoints consumed by other microservices via Feign.
 * These are NOT exposed through the API gateway to external callers —
 * they are cluster-internal paths called service-to-service.
 *
 * No JWT validation is applied here because the gateway never routes
 * /api/rides/user/{id}/summary etc. to external clients.
 * The existing M2 SecurityConfig must permit these paths.
 */
@RestController
@RequestMapping("/api/rides")
public class RideInternalController {

    private static final Logger log = LoggerFactory.getLogger(RideInternalController.class);

    private final RideInternalService rideInternalService;

    public RideInternalController(RideInternalService rideInternalService) {
        this.rideInternalService = rideInternalService;
    }

    // ══════════════════════════════════════════════════════════════
    //  User-side internal endpoints
    // ══════════════════════════════════════════════════════════════

    /**
     * GET /api/rides/user/{userId}/summary
     *
     * Called by user-service S1-F3 via Feign.
     * Returns ride counts and fare aggregates for a given user.
     */
    @GetMapping("/user/{userId}/summary")
    public ResponseEntity<RideSummaryDTO> getUserRideSummary(@PathVariable Long userId) {
        MDC.put("userId", userId.toString());
        log.info("Received GET /api/rides/user/{}/summary", userId);
        try {
            RideSummaryDTO summary = rideInternalService.getUserRideSummary(userId);
            log.info("Returning 200 for GET /api/rides/user/{}/summary", userId);
            return ResponseEntity.ok(summary);
        } finally {
            MDC.remove("userId");
        }
    }

    /**
     * GET /api/rides/user/{userId}/active-count
     *
     * Called by user-service S1-F4 via Feign.
     * Returns the count of active rides for the user.
     * Active = REQUESTED | ACCEPTED | IN_PROGRESS | COMPLETED | PAYMENT_PENDING
     */
    @GetMapping("/user/{userId}/active-count")
    public ResponseEntity<Integer> getUserActiveRideCount(@PathVariable Long userId) {
        MDC.put("userId", userId.toString());
        log.info("Received GET /api/rides/user/{}/active-count", userId);
        try {
            int count = (int) rideInternalService.getActiveRideCountForUser(userId);
            log.info("Returning 200 for GET /api/rides/user/{}/active-count: count={}",
                    userId, count);
            return ResponseEntity.ok(count);
        } finally {
            MDC.remove("userId");
        }
    }

    /**
     * GET /api/rides/user/{userId}/completed-count
     *
     * Called by user-service S1-F9 via Feign.
     * Returns the count of truly completed (COMPLETED | PAID) rides.
     */
    @GetMapping("/user/{userId}/completed-count")
    public ResponseEntity<Long> getUserCompletedRideCount(@PathVariable Long userId) {
        MDC.put("userId", userId.toString());
        log.info("Received GET /api/rides/user/{}/completed-count", userId);
        try {
            long count = rideInternalService.getCompletedRideCountForUser(userId);
            log.info("Returning 200 for GET /api/rides/user/{}/completed-count: count={}",
                    userId, count);
            return ResponseEntity.ok(count);
        } finally {
            MDC.remove("userId");
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  Driver-side internal endpoints
    // ══════════════════════════════════════════════════════════════

    /**
     * GET /api/rides/driver/{driverId}/summary?startDate=&endDate=
     *
     * Called by driver-service S2-F3 and S2-F12 via Feign.
     * Both params are optional — omit for all-time aggregation.
     */
    @GetMapping("/driver/{driverId}/summary")
    public ResponseEntity<DriverRideSummaryDTO> getDriverRideSummary(
            @PathVariable Long driverId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {

        MDC.put("driverId", driverId.toString());
        log.info("Received GET /api/rides/driver/{}/summary startDate={} endDate={}",
                driverId, startDate, endDate);
        try {
            DriverRideSummaryDTO summary =
                    rideInternalService.getDriverRideSummary(driverId, startDate, endDate);
            log.info("Returning 200 for GET /api/rides/driver/{}/summary", driverId);
            return ResponseEntity.ok(summary);
        } finally {
            MDC.remove("driverId");
        }
    }

    /**
     * GET /api/rides/driver/{driverId}/active-count
     *
     * Called by driver-service S2-F4 via Feign.
     * Returns the count of active rides blocking the OFFLINE transition.
     * Active = ACCEPTED | IN_PROGRESS | COMPLETED | PAYMENT_PENDING
     */
    @GetMapping("/driver/{driverId}/active-count")
    public ResponseEntity<Integer> getDriverActiveRideCount(@PathVariable Long driverId) {
        MDC.put("driverId", driverId.toString());
        log.info("Received GET /api/rides/driver/{}/active-count", driverId);
        try {
            int count = (int) rideInternalService.getActiveRideCountForDriver(driverId);
            log.info("Returning 200 for GET /api/rides/driver/{}/active-count: count={}",
                    driverId, count);
            return ResponseEntity.ok(count);
        } finally {
            MDC.remove("driverId");
        }
    }

    /**
     * GET /api/rides/driver/{driverId}/completed-count
     *
     * Called by driver-service S2-F6 via Feign.
     * Returns the count of truly completed (COMPLETED | PAID) rides for a driver.
     */
    @GetMapping("/driver/{driverId}/completed-count")
    public ResponseEntity<Long> getDriverCompletedRideCount(@PathVariable Long driverId) {
        MDC.put("driverId", driverId.toString());
        log.info("Received GET /api/rides/driver/{}/completed-count", driverId);
        try {
            long count = rideInternalService.getCompletedRideCountForDriver(driverId);
            log.info("Returning 200 for GET /api/rides/driver/{}/completed-count: count={}",
                    driverId, count);
            return ResponseEntity.ok(count);
        } finally {
            MDC.remove("driverId");
        }
    }
}