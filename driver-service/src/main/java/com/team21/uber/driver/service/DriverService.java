package com.team21.uber.driver.service;

import com.team21.uber.driver.dto.DriverEarningsDTO;
import com.team21.uber.driver.model.Driver;
import com.team21.uber.driver.repository.DriverRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class DriverService {

    private final DriverRepository driverRepository;

    public DriverService(DriverRepository driverRepository) {
        this.driverRepository = driverRepository;
    }

    public Optional<Driver> getDriverById(Long id) {
        return driverRepository.findById(id);
    }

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
    //S2-F3 START
    public DriverEarningsDTO getDriverEarnings(Long driverId, LocalDateTime startDate, LocalDateTime endDate) {

        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Driver not found"));

        List<Object[]> results = driverRepository.getDriverEarnings(driverId, startDate, endDate);
        Object[] result = results.isEmpty() ? new Object[]{0, 0, 0} : results.get(0);

        Long totalRides = ((Number) result[0]).longValue();
        Double totalEarnings = ((Number) result[1]).doubleValue();
        Double averageFare = ((Number) result[2]).doubleValue();

        return new DriverEarningsDTO(
                driver.getId(),
                driver.getName(),
                totalRides,
                totalEarnings,
                averageFare
        );
    }
    //S2-F3 FINISH
}