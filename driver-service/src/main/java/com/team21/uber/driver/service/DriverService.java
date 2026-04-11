package com.team21.uber.driver.service;

import com.team21.uber.driver.dto.AvailabilityUpdateRequest;
import com.team21.uber.driver.dto.DriverRatingRequest;
import com.team21.uber.driver.model.Driver;
import com.team21.uber.driver.model.DriverDocument;
import com.team21.uber.driver.repository.DriverDocumentRepository;
import com.team21.uber.driver.repository.DriverRepository;
import com.team21.uber.driver.repository.RideNativeRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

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
}