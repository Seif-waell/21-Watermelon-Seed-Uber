package com.team21.uber.ride.controller;

import com.team21.uber.ride.dto.RideAnalyticsDashboardDTO;
import com.team21.uber.ride.service.RideAnalyticsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/rides/analytics")
public class RideAnalyticsController {

    private final RideAnalyticsService service;

    public RideAnalyticsController(RideAnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<RideAnalyticsDashboardDTO> getDashboard(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(service.getDashboard(startDate, endDate));
    }
}