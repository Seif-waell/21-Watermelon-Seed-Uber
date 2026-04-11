package com.team21.uber.driver.controller;

import com.team21.uber.driver.dto.DriverExpiredDocument;
import com.team21.uber.driver.model.Driver;
import com.team21.uber.driver.model.DriverStatus;
import com.team21.uber.driver.service.DriverService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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

    // SEARCH DRIVERS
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
}