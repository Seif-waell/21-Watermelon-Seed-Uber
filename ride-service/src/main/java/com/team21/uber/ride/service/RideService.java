package com.team21.uber.ride.service;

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

// ── S3-f5 ──────────────────────────────────────────

    public List<Ride> filterByMetadata(String key, String value) {
        if (key == null || key.isBlank() || value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Key and value must not be blank");
        }
        return rideRepository.findByMetadataField(key, value);
    }
// ── Ride CRUD ──────────────────────────────────────────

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

    public void deleteRide(Long id) {
        getRideById(id);
        rideRepository.deleteById(id);
    }


}