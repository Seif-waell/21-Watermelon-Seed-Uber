package com.team21.uber.ride.service;

import com.team21.uber.ride.dto.RideAnalyticsDashboardDTO;
import com.team21.uber.ride.events.EntityObserver;
import com.team21.uber.ride.events.MongoEventLogger;
import com.team21.uber.ride.repository.RideAnalyticsDashboardRepository;
import com.team21.uber.ride.repository.RideEventRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class RideAnalyticsDashboardService {

    private final RideAnalyticsDashboardRepository dashboardRepository;
    private final List<EntityObserver> observers = new ArrayList<>();

    public RideAnalyticsDashboardService(RideAnalyticsDashboardRepository dashboardRepository,
                                         RideEventRepository rideEventRepository) {
        this.dashboardRepository = dashboardRepository;
        // Register the MongoDB event logger observer (bound to RIDE events)
        this.observers.add(new MongoEventLogger(rideEventRepository));
    }

    public void registerObserver(EntityObserver observer) {
        observers.add(observer);
    }

    public void unregisterObserver(EntityObserver observer) {
        observers.remove(observer);
    }

    private void notifyObservers(String eventType, Object payload) {
        for (EntityObserver observer : observers) {
            observer.onEvent(eventType, payload);
        }
    }

    /**
     * Cached for 10 minutes per spec (TTL set in Redis config / CacheConfig).
     * ANALYTICS_VIEWED logging must happen on EVERY call, even cache hits,
     * so it is performed OUTSIDE the @Cacheable boundary — see the controller.
     */
    @Cacheable(value = "ride-service", key = "'S3-F10::' + #startDate + '::' + #endDate")
    public RideAnalyticsDashboardDTO getDashboard(LocalDate startDate, LocalDate endDate) {

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("startDate must not be after endDate");
        }

        LocalDateTime start = startDate.atStartOfDay();                   // T00:00:00
        LocalDateTime end   = endDate.atTime(LocalTime.of(23, 59, 59, 999_000_000)); // T23:59:59.999

        // --- Aggregate summary ---
        Object[] summary = dashboardRepository.fetchAggregateSummary(start, end);
        long   totalRides     = summary[0] != null ? ((Number) summary[0]).longValue()   : 0L;
        double totalRevenue   = summary[1] != null ? ((Number) summary[1]).doubleValue() : 0.0;
        double averageRideFare= summary[2] != null ? ((Number) summary[2]).doubleValue() : 0.0;
        long   completedRides = summary[3] != null ? ((Number) summary[3]).longValue()   : 0L;

        double completionRate = totalRides > 0
                ? (double) completedRides / totalRides
                : 0.0;

        // --- Status breakdown ---
        List<Object[]> statusRows = dashboardRepository.fetchStatusBreakdown(start, end);
        Map<String, Long> ridesByStatus = new HashMap<>();
        for (Object[] row : statusRows) {
            String status = String.valueOf(row[0]);
            long   count  = row[1] != null ? ((Number) row[1]).longValue() : 0L;
            ridesByStatus.put(status, count);
        }

        return RideAnalyticsDashboardDTO.builder()
                .totalRides(totalRides)
                .totalRevenue(totalRevenue)
                .averageRideFare(averageRideFare)
                .completionRate(completionRate)
                .ridesByStatus(ridesByStatus)
                .build();
    }

    /**
     * Called by the controller AFTER (or before) serving the response — even on cache hits.
     * Logs ANALYTICS_VIEWED to MongoDB via the Observer chain.
     * ANALYTICS_VIEWED is a pure-observability action; it must NOT trigger cache invalidation.
     */
    public void logAnalyticsViewed(LocalDate startDate, LocalDate endDate) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("startDate", startDate.toString());
        payload.put("endDate",   endDate.toString());
        notifyObservers("ANALYTICS_VIEWED", payload);
    }
}