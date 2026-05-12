package com.team21.uber.ride.controller;

import com.team21.uber.contracts.dto.DriverRideSummaryDTO;
import com.team21.uber.contracts.dto.RideSummaryDTO;
import com.team21.uber.ride.repository.RideRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * M3 §5 — internal endpoints called by S1, S2 via Feign after DB isolation.
 * Exposed at /api/rides/{user,driver}/{id}/{summary,active-count,completed-count}.
 * Per spec these are accessible via gateway under the same /api/rides/** route.
 */
@RestController
@RequestMapping("/api/rides")
public class RideInternalController {

    private final RideRepository rideRepository;

    public RideInternalController(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    // ── User-facing aggregates (called from S1 user-service) ─────────

    @GetMapping("/user/{userId}/summary")
    public RideSummaryDTO getUserRideSummary(@PathVariable Long userId) {
        List<Object[]> rows = rideRepository.getUserRideSummary(userId);
        if (rows.isEmpty()) return RideSummaryDTO.empty();
        Object[] r = rows.get(0);
        long total      = ((Number) r[0]).longValue();
        long completed  = ((Number) r[1]).longValue();
        long cancelled  = ((Number) r[2]).longValue();
        double totalSpent = ((Number) r[3]).doubleValue();
        double avgFare   = ((Number) r[4]).doubleValue();
        return new RideSummaryDTO(total, completed, cancelled, totalSpent, avgFare);
    }

    @GetMapping("/user/{userId}/active-count")
    public int getUserActiveRideCount(@PathVariable Long userId) {
        return rideRepository.countActiveRidesByUserId(userId);
    }

    @GetMapping("/user/{userId}/completed-count")
    public long getUserCompletedRideCount(@PathVariable Long userId) {
        return rideRepository.countCompletedRidesByUserId(userId);
    }

    // ── Driver-facing aggregates (called from S2 driver-service) ─────

    @GetMapping("/driver/{driverId}/summary")
    public DriverRideSummaryDTO getDriverRideSummary(
            @PathVariable Long driverId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        LocalDateTime start = parseStart(startDate);
        LocalDateTime end   = parseEnd(endDate);
        List<Object[]> rows = rideRepository.getDriverRideSummary(driverId, start, end);
        if (rows.isEmpty()) return DriverRideSummaryDTO.empty();
        Object[] r = rows.get(0);
        long total       = ((Number) r[0]).longValue();
        double earnings  = ((Number) r[1]).doubleValue();
        double avg       = ((Number) r[2]).doubleValue();
        return new DriverRideSummaryDTO(total, earnings, avg);
    }

    @GetMapping("/driver/{driverId}/active-count")
    public int getDriverActiveRideCount(@PathVariable Long driverId) {
        return rideRepository.countActiveRidesByDriverId(driverId);
    }

    @GetMapping("/driver/{driverId}/completed-count")
    public long getDriverCompletedRideCount(@PathVariable Long driverId) {
        return rideRepository.countCompletedRidesByDriverId(driverId);
    }

    // ── Helpers ──────────────────────────────────────────────────────

    private LocalDateTime parseStart(String s) {
        if (s == null || s.isBlank()) return null;
        return LocalDate.parse(s.length() >= 10 ? s.substring(0, 10) : s).atStartOfDay();
    }

    private LocalDateTime parseEnd(String s) {
        if (s == null || s.isBlank()) return null;
        return LocalDate.parse(s.length() >= 10 ? s.substring(0, 10) : s).atTime(LocalTime.MAX);
    }
}
