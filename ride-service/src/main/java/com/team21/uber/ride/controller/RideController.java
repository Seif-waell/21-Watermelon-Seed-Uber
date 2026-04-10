package com.team21.uber.ride.controller;

import com.team21.uber.ride.dto.RideAnalyticsDTO;
import com.team21.uber.ride.model.Ride;
import com.team21.uber.ride.service.RideService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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

    // S3-F2
    @PutMapping("/{rideId}/assign")
    public ResponseEntity<Ride> assignDriver(
            @PathVariable Long rideId,
            @RequestParam Long driverId) {
        return ResponseEntity.ok(rideService.assignDriver(rideId, driverId));
    }
  
    // ── S3-f4 ──────────────────────────────────────────

   @PutMapping("/{id}/complete")
    public ResponseEntity<Ride> completeRide(@PathVariable Long id) {
        return ResponseEntity.ok(rideService.completeRide(id));
    }
 
    // ── S3-f5 ──────────────────────────────────────────
    @GetMapping("/metadata/search")
    public ResponseEntity<List<Ride>> filterByMetadata(
            @RequestParam String key,
            @RequestParam String value) {
        return ResponseEntity.ok(rideService.filterByMetadata(key, value));
    }
  
   
   // ── S3-f6 ──────────────────────────────────────────
    @GetMapping("/analytics")
    public ResponseEntity<RideAnalyticsDTO> getRideAnalytics(
            @RequestParam String startDate,
            @RequestParam String endDate) {
        LocalDateTime start = LocalDateTime.parse(startDate + "T00:00:00");
        LocalDateTime end   = LocalDateTime.parse(endDate + "T23:59:59");
        return ResponseEntity.ok(rideService.getRideAnalytics(start, end));
    }


    // ── Ride CRUD ──────────────────────────────────────────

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