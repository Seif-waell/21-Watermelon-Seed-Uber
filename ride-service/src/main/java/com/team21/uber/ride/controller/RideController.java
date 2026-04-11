package com.team21.uber.ride.controller;

import com.team21.uber.ride.dto.AddStopRequest;
import com.team21.uber.ride.dto.FareEstimateDTO;
import com.team21.uber.ride.dto.FareEstimateRequest;
import com.team21.uber.ride.dto.RideAnalyticsDTO;
import com.team21.uber.ride.dto.RideDetailsDTO;
import com.team21.uber.ride.model.Ride;
import com.team21.uber.ride.service.RideService;

import com.team21.uber.ride.service.RideService;
import com.team21.uber.ride.dto.AddStopRequest;
import com.team21.uber.ride.dto.FareEstimateDTO;
import com.team21.uber.ride.dto.FareEstimateRequest;
import com.team21.uber.ride.model.Ride;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
import com.team21.uber.ride.dto.RideAnalyticsDTO;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;

Qimport java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("api/rides")
public class RideController {

    private final RideService rideService;

    public RideController(RideService rideService) {
        this.rideService = rideService;
    }

    @PutMapping("/{id}/status")
    public Ride updateRideStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return rideService.updateRideStatus(id, body.get("status"));
    }
  
 // ── S3-f1 ──────────────────────────────────────────
    @GetMapping("/search")
    public List<Ride> searchRides(
            @RequestParam(required = false) String status,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {
        return rideService.searchRides(status, startDate, endDate);
    }

    // S3-F2
    @PutMapping("/{rideId}/assign")
    public ResponseEntity<Ride> assignDriver(
            @PathVariable Long rideId,
            @RequestParam Long driverId) {
        return ResponseEntity.ok(rideService.assignDriver(rideId, driverId));
    }

    // S3-F3
    @PostMapping("/estimate")
    public ResponseEntity<FareEstimateDTO> getFareEstimate(@RequestBody FareEstimateRequest request) {
        return ResponseEntity.ok(rideService.getFareEstimate(request));
    }

    // S3-F4
    @PutMapping("/{id}/complete")
    public ResponseEntity<Ride> completeRide(@PathVariable Long id) {
        return ResponseEntity.ok(rideService.completeRide(id));
    }

    // S3-F5
    @GetMapping("/metadata/search")
    public ResponseEntity<List<Ride>> filterByMetadata(
            @RequestParam String key,
            @RequestParam String value) {
        return ResponseEntity.ok(rideService.filterByMetadata(key, value));
    }

    // S3-F6
    @GetMapping("/analytics")
    public ResponseEntity<RideAnalyticsDTO> getRideAnalytics(
            @RequestParam String startDate,
            @RequestParam String endDate) {
        LocalDateTime start = LocalDateTime.parse(startDate + "T00:00:00");
        LocalDateTime end = LocalDateTime.parse(endDate + "T23:59:59");
        return ResponseEntity.ok(rideService.getRideAnalytics(start, end));
    }
    // S3-F7
    @PutMapping("/{id}/cancel")
    public ResponseEntity<Void> cancelRide(@PathVariable Long id) {
        rideService.cancelRide(id);
        return ResponseEntity.ok().build();
    }

    // S3-F8
    @PostMapping("/{rideId}/stops")
    public ResponseEntity<Ride> addStops(
            @PathVariable Long rideId,
            @RequestBody List<AddStopRequest> stops) {
        return ResponseEntity.ok(rideService.addStops(rideId, stops));
    }

    // S3-F9
    @GetMapping("/{rideId}/details")
    public ResponseEntity<RideDetailsDTO> getRideDetails(@PathVariable Long rideId) {
        return ResponseEntity.ok(rideService.getRideDetails(rideId));
    }

    // ── Ride CRUD ──────────────────────────────────────────

    // Ride CRUD
    @PostMapping
    public ResponseEntity<Ride> createRide(@RequestBody Ride ride) {
        return ResponseEntity.status(HttpStatus.CREATED).body(rideService.createRide(ride));
    }

    @GetMapping
    public List<Ride> getAllRides() {
        return rideService.getAllRides();
    }

    @GetMapping("/{id}")
    public Ride getRideById(@PathVariable Long id) {
        return rideService.getRideById(id);
    }

    @PutMapping("/{id}")
    public Ride updateRide(@PathVariable Long id, @RequestBody Ride ride) {
        return rideService.updateRide(id, ride);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRide(@PathVariable Long id) {
        rideService.deleteRide(id);
        return ResponseEntity.noContent().build();
    }
}
