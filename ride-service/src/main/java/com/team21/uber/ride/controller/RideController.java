package com.team21.uber.ride.controller;

import com.team21.uber.ride.dto.RideAnalyticsDTO;
import com.team21.uber.ride.model.Ride;
import com.team21.uber.ride.service.RideService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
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
    // ── S3-f6 ──────────────────────────────────────────
    @GetMapping("/analytics")
    public ResponseEntity<RideAnalyticsDTO> getRideAnalytics(
            @RequestParam String startDate,
            @RequestParam String endDate) {
        LocalDateTime start = LocalDateTime.parse(startDate + "T00:00:00");
        LocalDateTime end   = LocalDateTime.parse(endDate + "T23:59:59");
        return ResponseEntity.ok(rideService.getRideAnalytics(start, end));
    }


}