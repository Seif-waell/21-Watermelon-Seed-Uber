package com.team21.uber.ride.service;

import com.team21.uber.ride.dto.RideAnalyticsDTO;
import com.team21.uber.ride.model.Ride;
import com.team21.uber.ride.model.RideStatus;
import com.team21.uber.ride.repository.RideRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class RideService {

    private final RideRepository rideRepository;

    public RideService(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    public Ride updateRideStatus(Long id, String status) {
        Ride ride = rideRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ride not found"));

        try {
            ride.setStatus(RideStatus.valueOf(status));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid ride status");
        }

        return rideRepository.save(ride);
    }
// ── S3-f6 ──────────────────────────────────────────

    public RideAnalyticsDTO getRideAnalytics(LocalDateTime startDate, LocalDateTime endDate) {
        List<Object[]> results = rideRepository.getRideAnalytics(startDate, endDate);
        Object[] result = results.get(0);

        long totalRides = ((Number) result[0]).longValue();
        long completedRides = ((Number) result[1]).longValue();
        long cancelledRides = ((Number) result[2]).longValue();
        double totalRevenue = ((Number) result[3]).doubleValue();
        double averageFare = ((Number) result[4]).doubleValue();
        double completionRate = totalRides > 0 ? (completedRides * 100.0 / totalRides) : 0.0;

        return new RideAnalyticsDTO(totalRides, completedRides, cancelledRides,
                totalRevenue, averageFare, completionRate);

    }
}