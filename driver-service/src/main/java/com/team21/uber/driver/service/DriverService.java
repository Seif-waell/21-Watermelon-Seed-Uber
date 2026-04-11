package com.team21.uber.driver.service;

import com.team21.uber.driver.dto.AvailabilityUpdateRequest;
import com.team21.uber.driver.dto.DriverRatingRequest;
import com.team21.uber.driver.dto.TopDriverDTO;
import com.team21.uber.driver.model.Driver;
import com.team21.uber.driver.repository.DriverRepository;
import com.team21.uber.driver.repository.RideNativeRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class DriverService {

    private final DriverRepository driverRepository;
    private final RideNativeRepository rideNativeRepository;

    public DriverService(DriverRepository driverRepository, RideNativeRepository rideNativeRepository) {
        this.driverRepository = driverRepository;
        this.rideNativeRepository = rideNativeRepository;
    }

    // Shared helper method used by multiple features
    public Optional<Driver> getDriverById(Long id) {
        return driverRepository.findById(id);
    }

    // Start of S2-F2: Update Vehicle Details

    public Driver updateVehicleDetails(Driver driver, Map<String, Object> vehicleDetails) {
        Map<String, Object> existingVehicleDetails = driver.getVehicleDetails();

        if (existingVehicleDetails == null) {
            existingVehicleDetails = new HashMap<>();
        }

        if (vehicleDetails != null) {
            existingVehicleDetails.putAll(vehicleDetails);
        }

        driver.setVehicleDetails(existingVehicleDetails);
        return driverRepository.save(driver);
    }

    // End of S2-F2


    // Start of S2-F4: Update Driver Availability

    public boolean hasActiveRides(Long driverId) {
        return rideNativeRepository.hasActiveRides(driverId);
    }

    @Transactional
    public Driver updateAvailability(Driver driver, AvailabilityUpdateRequest request) {
        driver.setStatus(request.getStatus());
        return driverRepository.save(driver);
    }

    // End of S2-F4

    //Start of S2-F6: Top Rated Driver Report(DTO)
    public List<TopDriverDTO> getTopRatedDrivers(int limit) {

        List<Object[]> results = driverRepository.findTopRatedDrivers(limit);

        List<TopDriverDTO> topDrivers = new ArrayList<>();

        for (Object[] row : results) {
            Long driverId = ((Number) row[0]).longValue();
            String name = (String) row[1];
            Double rating = ((Number) row[2]).doubleValue();
            Long totalRides = ((Number) row[3]).longValue();

            topDrivers.add(new TopDriverDTO(driverId, name, rating, totalRides));
        }

        return topDrivers;
    }
    //End of S2-F6


    // Start of S2-F7: Rate a Driver After Ride

    public boolean rideExists(Long rideId) {
        return rideNativeRepository.rideExists(rideId);
    }

    public boolean isCompletedRideForDriver(Long rideId, Long driverId) {
        return rideNativeRepository.isCompletedRideForDriver(rideId, driverId);
    }

    @Transactional
    public Driver rateDriver(Driver driver, DriverRatingRequest request) {
        double currentRating = driver.getRating() == null ? 0.0 : driver.getRating();
        int currentTotalRatings = driver.getTotalRatings() == null ? 0 : driver.getTotalRatings();

        double newAverage = ((currentRating * currentTotalRatings) + request.getRating())
                / (currentTotalRatings + 1);

        driver.setRating(newAverage);
        driver.setTotalRatings(currentTotalRatings + 1);

        return driverRepository.save(driver);
    }

    // End of S2-F7
}