package com.team21.uber.driver.controller;

import com.team21.uber.driver.dto.AvailabilityUpdateRequest;
import com.team21.uber.driver.dto.DriverEarningsDTO;
import com.team21.uber.driver.dto.DriverExpiredDocument;
import com.team21.uber.driver.dto.DriverRatingRequest;
import com.team21.uber.driver.dto.TopDriverDTO;
import com.team21.uber.driver.model.Driver;
import com.team21.uber.driver.model.DriverStatus;
import com.team21.uber.driver.service.DriverService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/drivers")
public class DriverController {

    private final DriverService driverService;

    public DriverController(DriverService driverService) {
        this.driverService = driverService;
    }

    // CREATE DRIVER
    @PostMapping
    public ResponseEntity<Driver> createDriver(@RequestBody Driver driver) {
        return ResponseEntity.ok(driverService.createDriver(driver));
    }

    // GET ALL DRIVERS
    @GetMapping
    public ResponseEntity<List<Driver>> getAllDrivers() {
        return ResponseEntity.ok(driverService.getAllDrivers());
    }

    // GET DRIVER BY ID
    @GetMapping("/{id}")
    public ResponseEntity<Driver> getDriverById(@PathVariable Long id) {
        return ResponseEntity.ok(driverService.getDriverByIdOrThrow(id));
    }

    // UPDATE DRIVER
    @PutMapping("/{id}")
    public ResponseEntity<Driver> updateDriver(@PathVariable Long id, @RequestBody Driver driver) {
        return ResponseEntity.ok(driverService.updateDriver(id, driver));
    }

    // DELETE DRIVER
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDriver(@PathVariable Long id) {
        driverService.deleteDriver(id);
        return ResponseEntity.noContent().build();
    }

    // SEARCH DRIVERS (S2-F1)
    @GetMapping("/search")
    public ResponseEntity<List<Driver>> searchDrivers(
            @RequestParam(required = false) DriverStatus status,
            @RequestParam(required = false) Double minRating,
            @RequestParam(required = false) Double maxRating) {

        return ResponseEntity.ok(
                driverService.searchDrivers(status, minRating, maxRating)
        );
    }

    // GET DRIVER RATING
    @GetMapping("/{driverId}/rating")
    public ResponseEntity<Double> getDriverRating(@PathVariable Long driverId) {
        return ResponseEntity.ok(
                driverService.getDriverRating(driverId)
        );
    }

    // UPDATE DRIVER STATUS
    @PatchMapping("/{driverId}/status")
    public ResponseEntity<Driver> updateDriverStatus(
            @PathVariable Long driverId,
            @RequestParam DriverStatus status) {

        return ResponseEntity.ok(
                driverService.updateDriverStatus(driverId, status)
        );
    }
    @GetMapping("/vehicle-type")
    public ResponseEntity<List<Driver>> getDriversByVehicleType(
            @RequestParam String type,
            @RequestParam(required = false) DriverStatus status) {

        return ResponseEntity.ok(
                driverService.getDriversByVehicleType(type, status)
        );
    }
    @GetMapping("/documents/expired")
    public ResponseEntity<List<DriverExpiredDocument>> getExpiredDocuments() {
        return ResponseEntity.ok(
                driverService.getDriversWithExpiredDocuments()
        );
    }
    // Start of S2-F2: Update Vehicle Details

    @PutMapping("/{id}/vehicle")
    public ResponseEntity<?> updateVehicleDetails(@PathVariable Long id,
                                                  @RequestBody Map<String, Object> vehicleDetails) {
        Optional<Driver> optionalDriver = driverService.getDriverById(id);

        if (optionalDriver.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Driver not found");
        }

        Driver updatedDriver = driverService.updateVehicleDetails(optionalDriver.get(), vehicleDetails);
        return ResponseEntity.ok(updatedDriver);
    }

    // End of S2-F2

    // Start of S2-F4: Update Driver Availability

    @PutMapping("/{id}/availability")
    public ResponseEntity<?> updateAvailability(@PathVariable Long id,
                                                @RequestBody AvailabilityUpdateRequest request) {
        Optional<Driver> optionalDriver = driverService.getDriverById(id);

        if (optionalDriver.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Driver not found");
        }

        if (request == null || request.getStatus() == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Status is required");
        }

        if (request.getStatus() == DriverStatus.OFFLINE && driverService.hasActiveRides(id)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Driver cannot go OFFLINE while having active rides");
        }

        driverService.updateAvailability(optionalDriver.get(), request);
        return ResponseEntity.ok().build();
    }

    // End of S2-F4

    //Start of S2-F6 Top Rated Drivers
    @GetMapping("/reports/top-rated")
    public List<TopDriverDTO> getTopRatedDrivers(@RequestParam int limit) {
        return driverService.getTopRatedDrivers(limit);
    }
    //End of S2-F6


    // Start of S2-F7: Rate a Driver After Ride

    @PostMapping("/{id}/rate")
    public ResponseEntity<?> rateDriver(@PathVariable Long id,
                                        @RequestBody DriverRatingRequest request) {
        Optional<Driver> optionalDriver = driverService.getDriverById(id);

        if (optionalDriver.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Driver not found");
        }

        if (request == null || request.getRideId() == null || request.getRating() == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("rideId and rating are required");
        }

        if (request.getRating() < 1 || request.getRating() > 5) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Rating must be between 1 and 5");
        }

        if (!driverService.rideExists(request.getRideId())) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Ride not found");
        }

        if (!driverService.isCompletedRideForDriver(request.getRideId(), id)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Ride must belong to this driver and be COMPLETED");
        }

        driverService.rateDriver(optionalDriver.get(), request);
        return ResponseEntity.ok().build();
    }

    // End of S2-F7

    //start of S2-F8 Verify driver document
    @PutMapping("/{driverId}/documents/{documentId}/verify")
    public Driver verifyDocument(
            @PathVariable Long driverId,
            @PathVariable Long documentId,
            @RequestBody Map<String, Object> body
    ) {
        Long verifiedBy = Long.valueOf(body.get("verifiedBy").toString());

        return driverService.verifyDriverDocument(driverId, documentId, verifiedBy);
    }
    //end of S2-F8

    //S2-F3 START
    @GetMapping("/{id}/earnings")
    public DriverEarningsDTO getDriverEarnings(
            @PathVariable Long id,
            @RequestParam String startDate,
            @RequestParam String endDate
    ){return driverService.getDriverEarnings(
            id,
            LocalDate.parse(startDate).atStartOfDay(),
            LocalDate.parse(endDate).atTime(23, 59, 59)
    );

    }
    //S2-F3 FINISH



}