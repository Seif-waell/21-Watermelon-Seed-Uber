package com.team21.uber.driver.service;

import com.team21.uber.driver.dto.AvailabilityUpdateRequest;
import com.team21.uber.driver.dto.DriverEarningsDTO;
import com.team21.uber.driver.dto.DriverExpiredDocument;
import com.team21.uber.driver.dto.DriverRatingRequest;
import com.team21.uber.driver.dto.TopDriverDTO;
import com.team21.uber.driver.model.DocumentType;
import com.team21.uber.driver.model.Driver;
import com.team21.uber.driver.model.DriverDocument;
import com.team21.uber.driver.model.DriverStatus;
import com.team21.uber.driver.repository.DriverDocumentRepository;
import com.team21.uber.driver.repository.DriverRepository;
import com.team21.uber.driver.repository.RideNativeRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class DriverService {

    private final DriverRepository driverRepository;
    private final RideNativeRepository rideNativeRepository;
    private final DriverDocumentRepository driverDocumentRepository;

    public DriverService(DriverRepository driverRepository, RideNativeRepository rideNativeRepository, DriverDocumentRepository driverDocumentRepository) {
        this.driverRepository = driverRepository;
        this.rideNativeRepository = rideNativeRepository;
        this.driverDocumentRepository=driverDocumentRepository;
    }



    // ── Driver CRUD ──────────────────────────────────────────────

    // GET ALL DRIVERS
    public List<Driver> getAllDrivers() {
        return driverRepository.findAll();
    }

    // GET DRIVER BY ID
    public Driver getDriverByIdOrThrow(Long id) {
        return driverRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Driver not found"));
    }

    // UPDATE DRIVER
    public Driver updateDriver(Long id, Driver updatedDriver) {
        Driver existing = driverRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Driver not found"));

        if (updatedDriver.getName() != null)          existing.setName(updatedDriver.getName());
        if (updatedDriver.getEmail() != null)         existing.setEmail(updatedDriver.getEmail());
        if (updatedDriver.getPhone() != null)         existing.setPhone(updatedDriver.getPhone());
        if (updatedDriver.getLicenseNumber() != null) existing.setLicenseNumber(updatedDriver.getLicenseNumber());
        if (updatedDriver.getStatus() != null)        existing.setStatus(updatedDriver.getStatus());
        if (updatedDriver.getRating() != null)        existing.setRating(updatedDriver.getRating());
        if (updatedDriver.getTotalRatings() != null)  existing.setTotalRatings(updatedDriver.getTotalRatings());
        if (updatedDriver.getVehicleDetails() != null) existing.setVehicleDetails(updatedDriver.getVehicleDetails());

        return driverRepository.save(existing);
    }

    // DELETE DRIVER
    public void deleteDriver(Long id) {
        if (!driverRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Driver not found");
        }
        driverRepository.deleteById(id);
    }

    // ── DriverDocument CRUD ──────────────────────────────────────

    // CREATE DOCUMENT
    public DriverDocument createDocument(Long driverId, DriverDocument document) {
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Driver not found"));
        document.setDriver(driver);
        return driverDocumentRepository.save(document);
    }

    // GET ALL DOCUMENTS
    public List<DriverDocument> getAllDocuments() {
        return driverDocumentRepository.findAll();
    }

    // GET DOCUMENT BY ID
    public DriverDocument getDocumentByIdOrThrow(Long id) {
        return driverDocumentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
    }

    // UPDATE DOCUMENT
    public DriverDocument updateDocument(Long id, DriverDocument updatedDocument) {
        DriverDocument existing = driverDocumentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));

        if (updatedDocument.getType() != null)        existing.setType(updatedDocument.getType());
        if (updatedDocument.getDocumentUrl() != null) existing.setDocumentUrl(updatedDocument.getDocumentUrl());
        if (updatedDocument.getExpiryDate() != null)  existing.setExpiryDate(updatedDocument.getExpiryDate());
        if (updatedDocument.getVerified() != null)    existing.setVerified(updatedDocument.getVerified());
        if (updatedDocument.getMetadata() != null)    existing.setMetadata(updatedDocument.getMetadata());

        return driverDocumentRepository.save(existing);
    }

    // DELETE DOCUMENT
    public void deleteDocument(Long id) {
        if (!driverDocumentRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found");
        }
        driverDocumentRepository.deleteById(id);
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

        // Validate range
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

    //Start of S2-F8 Verify driver document
    @Transactional
    public Driver verifyDriverDocument(Long driverId, Long documentId, Long verifiedBy) {

        // 1. Find driver
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Driver not found"));

        // 2. Find document
        DriverDocument document = driverDocumentRepository.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));

        // 3. Check belongs to driver
        if (!document.getDriver().getId().equals(driverId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Document does not belong to this driver");
        }

        // 4. Check expiry
        if (document.getExpiryDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Document is expired");
        }

        // 5. Check ADMIN (temporary)
        String role = driverRepository.getUserRole(verifiedBy);

        if(role==null){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
        if (!role.equals("ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is not admin");
        }

        // 6. Update document
        document.setVerified(true);

        Map<String, Object> metadata = document.getMetadata();
        if (metadata == null) {
            metadata = new HashMap<>();
        }

        metadata.put("verifiedAt", LocalDateTime.now().toString());
        metadata.put("verifiedBy", verifiedBy);

        document.setMetadata(metadata);

        driverDocumentRepository.save(document);

        return driver;
    }
    //End of S2-F8


    // Shared helper method used by multiple features
    public Optional<Driver> getDriverById(Long id) {
        return driverRepository.findById(id);
    }
    // UPDATE DRIVER STATUS
    public Driver updateDriverStatus(Long driverId, DriverStatus status) {
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() ->
                        new RuntimeException("Driver not found with id: " + driverId));

        driver.setStatus(status);
        return driverRepository.save(driver);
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