package com.team21.uber.ride.controller;

import com.team21.uber.ride.dto.RideAnalyticsDashboardDTO;
import com.team21.uber.ride.service.RideAnalyticsDashboardService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/rides")
public class RideAnalyticsDashboardController {

    private final RideAnalyticsDashboardService dashboardService;

    public RideAnalyticsDashboardController(RideAnalyticsDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/analytics/dashboard")
    public ResponseEntity<?> getRideAnalyticsDashboard(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        if (startDate.isAfter(endDate)) {
            return ResponseEntity.badRequest().body("startDate must not be after endDate");
        }

        // Log ANALYTICS_VIEWED on every call (cache hits included).
        // Placed before the cached call so it always runs regardless of outcome.
        dashboardService.logAnalyticsViewed(startDate, endDate);

        RideAnalyticsDashboardDTO dto = dashboardService.getDashboard(startDate, endDate);
        return ResponseEntity.ok(dto);
    }
}