package com.team21.uber.driver.service;

import com.team21.uber.driver.dto.DriverExpiredDocument;
import com.team21.uber.driver.model.DocumentType;
import com.team21.uber.driver.model.Driver;
import com.team21.uber.driver.model.DriverStatus;
import com.team21.uber.driver.repository.DriverRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DriverService {

    private final DriverRepository driverRepository;

    public DriverService(DriverRepository driverRepository) {
        this.driverRepository = driverRepository;
    }

    // CREATE DRIVER (NEW)
    public Driver createDriver(Driver driver) {

        // default safe values
        if (driver.getStatus() == null) {
            driver.setStatus(DriverStatus.OFFLINE);
        }

        if (driver.getRating() == null) {
            driver.setRating(0.0);
        }

        if (driver.getTotalRatings() == null) {
            driver.setTotalRatings(0);
        }

        return driverRepository.save(driver);
    }

    // SEARCH DRIVERS (status + min/max rating sorted DESC)
    public List<Driver> searchDrivers(DriverStatus status, Double minRating, Double maxRating) {

        // ✅ Validate range
        if (minRating != null && maxRating != null && minRating > maxRating) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "minRating cannot be greater than maxRating"
            );
        }

        //values if not provided
        if (minRating == null) {
            minRating = 0.0;
        }

        if (maxRating == null) {
            maxRating = 5.0;
        }

        //Handle optional status
        if (status != null) {
            return driverRepository
                    .findByStatusAndRatingBetweenOrderByRatingDesc(
                            status,
                            minRating,
                            maxRating
                    );
        } else {
            return driverRepository
                    .findByRatingBetweenOrderByRatingDesc(
                            minRating,
                            maxRating
                    );
        }
    }

    // GET DRIVER RATING
    public Double getDriverRating(Long driverId) {
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() ->
                        new RuntimeException("Driver not found with id: " + driverId));

        return driver.getRating();
    }

    // UPDATE DRIVER STATUS
    public Driver updateDriverStatus(Long driverId, DriverStatus status) {
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() ->
                        new RuntimeException("Driver not found with id: " + driverId));

        driver.setStatus(status);
        return driverRepository.save(driver);
    }
    //9.2.5
    public List<Driver> getDriversByVehicleType(String type, DriverStatus status) {

    if (type == null || type.isEmpty()) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "vehicle type is required"
        );
    }

    return driverRepository.findByVehicleTypeAndOptionalStatus(
            type,
            status != null ? status.name() : null
    );
}
//9.2.9
public List<DriverExpiredDocument> getDriversWithExpiredDocuments() {

      List<Driver> drivers = driverRepository.findAll();

    return drivers.stream()

            // ✅ filter drivers with at least one expired document
            .filter(driver ->
                    driver.getDriverDocuments() != null &&
                    driver.getDriverDocuments().stream()
                            .anyMatch(doc ->
                                    doc.getExpiryDate().isBefore(LocalDate.now())
                            )
            )

            // ✅ map to DTO
            .map(driver -> {

                List<DocumentType> expiredDocuments = driver.getDriverDocuments()
                        .stream()
                        .filter(doc ->
                                doc.getExpiryDate().isBefore(LocalDate.now())
                        )
                        .map(doc -> doc.getType()) 
                        .collect(Collectors.toList());

                return new DriverExpiredDocument(
                        driver.getId(),
                        driver.getName(),
                        driver.getStatus(),
                        expiredDocuments
                );
            })

            .collect(Collectors.toList());
}
}