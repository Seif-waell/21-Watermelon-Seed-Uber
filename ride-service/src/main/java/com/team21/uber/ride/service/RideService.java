package com.team21.uber.ride.service;

import java.time.LocalDate;
import com.team21.uber.ride.dto.AddStopRequest;
import com.team21.uber.ride.dto.RideAnalyticsDTO;
import com.team21.uber.ride.dto.FareEstimateDTO;
import com.team21.uber.ride.dto.FareEstimateRequest;
import com.team21.uber.ride.dto.RideDetailsDTO;
import com.team21.uber.ride.model.Ride;
import com.team21.uber.ride.model.RideStatus;
import com.team21.uber.ride.model.RideStop;
import com.team21.uber.ride.model.RideStopStatus;
import com.team21.uber.ride.repository.RideRepository;
import com.team21.uber.ride.repository.RideStopRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class RideService {

    private final RideRepository rideRepository;
    private final RideStopRepository rideStopRepository;

    public RideService(RideRepository rideRepository, RideStopRepository rideStopRepository) {
        this.rideRepository = rideRepository;
        this.rideStopRepository = rideStopRepository;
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


    // S3-F1
    public List<Ride> searchRides(String status, LocalDate startDate, LocalDate endDate) {
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(23, 59, 59);
        if (status != null) {
            RideStatus rideStatus = RideStatus.valueOf(status.toUpperCase());
            return rideRepository.findByStatusAndRequestedAtBetweenOrderByRequestedAtDesc(rideStatus, start, end);
        }
        return rideRepository.findByRequestedAtBetweenOrderByRequestedAtDesc(start, end);
    }

    // S3-F2
    @Transactional
    public Ride assignDriver(Long rideId, Long driverId) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ride not found"));
        if (ride.getStatus() != RideStatus.REQUESTED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ride is not in REQUESTED status");
        }
        String driverStatus = rideRepository.findDriverStatusById(driverId);
        if (driverStatus == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Driver not found");
        }
        if (!driverStatus.equals("AVAILABLE")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Driver is not AVAILABLE");
        }
        ride.setDriverId(driverId);
        ride.setStatus(RideStatus.ACCEPTED);
        rideRepository.updateDriverStatus(driverId, "BUSY");
        return rideRepository.save(ride);
    }

    // S3-F3
    public FareEstimateDTO getFareEstimate(FareEstimateRequest request) {
        double dLat = request.getDropoffLatitude() - request.getPickupLatitude();
        double dLon = request.getDropoffLongitude() - request.getPickupLongitude();
        double distance = Math.sqrt(dLat * dLat + dLon * dLon) * 111;
        double duration = (distance / 40) * 60;
        int nearbyCount = rideRepository.countNearbyActiveRides(
                request.getPickupLatitude() - 0.01, request.getPickupLatitude() + 0.01,
                request.getPickupLongitude() - 0.01, request.getPickupLongitude() + 0.01);
        double surgeMultiplier;
        if (nearbyCount <= 10) surgeMultiplier = 1.0;
        else if (nearbyCount <= 20) surgeMultiplier = 1.5;
        else surgeMultiplier = 2.0;
        double fare = 15.0 * distance * surgeMultiplier;
        return new FareEstimateDTO(
                Math.round(distance * 10.0) / 10.0,
                Math.round(duration * 10.0) / 10.0,
                Math.round(fare * 10.0) / 10.0,
                surgeMultiplier);
    }

    // S3-F4
    @Transactional
    public Ride completeRide(Long id) {
        Ride ride = rideRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ride not found"));
        if (ride.getStatus() != RideStatus.IN_PROGRESS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ride must be IN_PROGRESS to complete. Current status: " + ride.getStatus());
        }
        ride.setStatus(RideStatus.COMPLETED);
        ride.setCompletedAt(LocalDateTime.now());
        if (ride.getFare() == null) {
            double distance = Math.sqrt(
                    Math.pow(ride.getDropoffLatitude() - ride.getPickupLatitude(), 2) +
                    Math.pow(ride.getDropoffLongitude() - ride.getPickupLongitude(), 2)) * 111;
            ride.setFare(Math.round(15.0 * distance * 100.0) / 100.0);
        }
        Ride saved = rideRepository.save(ride);
        if (saved.getDriverId() != null) {
            rideRepository.setDriverAvailable(saved.getDriverId());
        }
        rideRepository.createPendingPayment(saved.getId(), saved.getUserId(), saved.getFare());
        return saved;
    }

    // S3-F5
    public List<Ride> filterByMetadata(String key, String value) {
        if (key == null || key.isBlank() || value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Key and value must not be blank");
        }
        return rideRepository.findByMetadataField(key, value);
    }

    // S3-F6
    public RideAnalyticsDTO getRideAnalytics(LocalDateTime startDate, LocalDateTime endDate) {
        List<Object[]> results = rideRepository.getRideAnalytics(startDate, endDate);
        Object[] result = results.get(0);
        long totalRides = ((Number) result[0]).longValue();
        long completedRides = ((Number) result[1]).longValue();
        long cancelledRides = ((Number) result[2]).longValue();
        double totalRevenue = ((Number) result[3]).doubleValue();
        double averageFare = ((Number) result[4]).doubleValue();
        double completionRate = totalRides > 0 ? (completedRides * 100.0 / totalRides) : 0.0;
        return new RideAnalyticsDTO(totalRides, completedRides, cancelledRides, totalRevenue, averageFare, completionRate);
    }

    // S3-F7
    @Transactional
    public void cancelRide(Long id) {
        Ride ride = rideRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ride not found"));
        if (ride.getStatus() != RideStatus.REQUESTED && ride.getStatus() != RideStatus.ACCEPTED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only REQUESTED or ACCEPTED rides can be cancelled");
        }
        ride.setStatus(RideStatus.CANCELLED);
        if (ride.getDriverId() != null) {
            rideRepository.updateDriverStatus(ride.getDriverId(), "AVAILABLE");
        }
        rideRepository.save(ride);
    }

    // S3-F8
    @Transactional
    public Ride addStops(Long rideId, List<AddStopRequest> stopRequests) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ride not found"));
        if (ride.getStatus() != RideStatus.REQUESTED && ride.getStatus() != RideStatus.ACCEPTED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot add stops to a ride that is not REQUESTED or ACCEPTED");
        }
        for (AddStopRequest req : stopRequests) {
            if (req.getLatitude() == null || req.getLongitude() == null
                    || req.getAddress() == null || req.getAddress().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Each stop must have latitude, longitude, and address");
            }
        }
        int maxOrder = rideStopRepository.findMaxStopOrderByRideId(rideId);
        List<RideStop> newStops = new ArrayList<>();
        for (AddStopRequest req : stopRequests) {
            maxOrder++;
            RideStop stop = new RideStop();
            stop.setLatitude(req.getLatitude());
            stop.setLongitude(req.getLongitude());
            stop.setAddress(req.getAddress());
            stop.setMetadata(req.getMetadata());
            stop.setStopOrder(maxOrder);
            stop.setStatus(RideStopStatus.PENDING);
            stop.setRide(ride);
            newStops.add(stop);
        }
        rideStopRepository.saveAll(newStops);
        return rideRepository.findById(rideId).get();
    }

    // S3-F9
    public RideDetailsDTO getRideDetails(Long rideId) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ride not found"));
        List<RideStop> stops = rideStopRepository.findByRideIdOrderByStopOrderAsc(rideId);
        int totalStops = stops.size();
        long completedStops = stops.stream()
                .filter(s -> s.getStatus() == RideStopStatus.REACHED)
                .count();
        return new RideDetailsDTO(
                ride.getId(),
                ride.getUserId(),
                ride.getDriverId(),
                ride.getStatus(),
                ride.getFare(),
                ride.getMetadata(),
                stops,
                totalStops,
                completedStops);
    }

    // ── Ride CRUD ──────────────────────────────────────────

    // Ride CRUD
    public Ride createRide(Ride ride) {
        ride.setRequestedAt(LocalDateTime.now());
        ride.setStatus(RideStatus.REQUESTED);
        return rideRepository.save(ride);
    }

    public List<Ride> getAllRides() {
        return rideRepository.findAll();
    }

    public Ride getRideById(Long id) {
        return rideRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ride not found"));
    }

    public Ride updateRide(Long id, Ride updated) {
        Ride ride = getRideById(id);
        ride.setUserId(updated.getUserId());
        ride.setDriverId(updated.getDriverId());
        ride.setPickupLatitude(updated.getPickupLatitude());
        ride.setPickupLongitude(updated.getPickupLongitude());
        ride.setDropoffLatitude(updated.getDropoffLatitude());
        ride.setDropoffLongitude(updated.getDropoffLongitude());
        ride.setStatus(updated.getStatus());
        ride.setFare(updated.getFare());
        ride.setMetadata(updated.getMetadata());
        ride.setCompletedAt(updated.getCompletedAt());
        return rideRepository.save(ride);
    }

    // ── S3-F8 ──────────────────────────────────────────
    @Transactional
    public Ride addStops(Long rideId, List<AddStopRequest> stopRequests) {
        // Find ride or 404
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ride not found"));

        // Validate ride status is REQUESTED or ACCEPTED
        if (ride.getStatus() != RideStatus.REQUESTED && ride.getStatus() != RideStatus.ACCEPTED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot add stops to a ride that is not REQUESTED or ACCEPTED");
        }

        // Validate each stop has coordinates and address
        for (AddStopRequest req : stopRequests) {
            if (req.getLatitude() == null || req.getLongitude() == null
                    || req.getAddress() == null || req.getAddress().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Each stop must have latitude, longitude, and address");
            }
        }

        // Get current max stop order, new stops continue from there
        int maxOrder = rideStopRepository.findMaxStopOrderByRideId(rideId);

        // Create RideStop entities
        List<RideStop> newStops = new ArrayList<>();
        for (AddStopRequest req : stopRequests) {
            maxOrder++;
            RideStop stop = new RideStop();
            stop.setLatitude(req.getLatitude());
            stop.setLongitude(req.getLongitude());
            stop.setAddress(req.getAddress());
            stop.setMetadata(req.getMetadata());
            stop.setStopOrder(maxOrder);
            stop.setStatus(RideStopStatus.PENDING);
            stop.setRide(ride);
            newStops.add(stop);
        }

        // Save all stops
        rideStopRepository.saveAll(newStops);

        // Return updated ride with stops ordered by stopOrder
        return rideRepository.findById(rideId).get();
    }

    public void deleteRide(Long id) {
        getRideById(id);
        rideRepository.deleteById(id);
    }
}
