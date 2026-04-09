package com.team21.uber.ride.service;


import com.team21.uber.ride.model.Ride;

import com.team21.uber.ride.model.RideStatus;

import com.team21.uber.ride.repository.RideRepository;


import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class RideService {

    private final RideRepository rideRepository;

    public RideService(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    public List<Ride> searchRides(
            String status,
            LocalDate startDate,
            LocalDate endDate
    ) {

        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(23, 59, 59);

        if (status != null) {
            RideStatus rideStatus = RideStatus.valueOf(status.toUpperCase());
            return rideRepository
                    .findByStatusAndRequestedAtBetweenOrderByRequestedAtDesc(
                            rideStatus, start, end
                    );
        }

        return rideRepository
                .findByRequestedAtBetweenOrderByRequestedAtDesc(start, end);
    }
    public Ride saveRide(Ride ride) {
        return rideRepository.save(ride);
    }
}