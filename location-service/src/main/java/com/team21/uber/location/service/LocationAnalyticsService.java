package com.team21.uber.location.service;

import com.team21.uber.location.adapter.CassandraRowAdapter;
import com.team21.uber.location.adapter.MongoDocumentAdapter;
import com.team21.uber.location.dto.LocationAnalyticsDTO;
import com.team21.uber.location.dto.LocationTrackingDTO;
import com.team21.uber.location.dto.LocationTrackingRequest;
import com.team21.uber.location.events.EventPublisher;
import com.team21.uber.location.events.LocationEvent;
import com.team21.uber.location.events.LocationEventRepository;
import com.team21.uber.location.exception.BadRequestException;
import com.team21.uber.location.model.LocationTrackingEvent;
import com.team21.uber.location.repository.LocationTrackingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Service for the M2 location analytics + tracking endpoints (S4-F10/F11/F12).
 * All NoSQL infrastructure is optional via ObjectProvider — soft fails when unavailable.
 */
@Service
public class LocationAnalyticsService {

    private static final Logger log = LoggerFactory.getLogger(LocationAnalyticsService.class);

    private final EventPublisher eventPublisher;
    private final ObjectProvider<LocationEventRepository> locationEventRepoProvider;
    private final ObjectProvider<LocationTrackingRepository> trackingRepoProvider;
    private final MongoDocumentAdapter mongoDocumentAdapter;
    private final CassandraRowAdapter cassandraRowAdapter;

    public LocationAnalyticsService(EventPublisher eventPublisher,
                                    ObjectProvider<LocationEventRepository> locationEventRepoProvider,
                                    ObjectProvider<LocationTrackingRepository> trackingRepoProvider,
                                    MongoDocumentAdapter mongoDocumentAdapter,
                                    CassandraRowAdapter cassandraRowAdapter) {
        this.eventPublisher = eventPublisher;
        this.locationEventRepoProvider = locationEventRepoProvider;
        this.trackingRepoProvider = trackingRepoProvider;
        this.mongoDocumentAdapter = mongoDocumentAdapter;
        this.cassandraRowAdapter = cassandraRowAdapter;
    }

    /* ----------------------------- helpers ----------------------------- */

    private void publish(String action, String driverId, Map<String, Object> extra) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("driverId", driverId);
            payload.put("action", action);
            if (extra != null) payload.putAll(extra);
            eventPublisher.notifyObservers(action, payload);
        } catch (Exception ex) {
            log.warn("Failed to publish event {}: {}", action, ex.getMessage());
        }
    }

    private void validateDriverId(String driverId) {
        if (driverId == null || driverId.isBlank()) {
            throw new BadRequestException("driverId must not be blank");
        }
    }

    private void validateCoordinates(Double latitude, Double longitude) {
        if (latitude == null || longitude == null) {
            throw new BadRequestException("latitude and longitude are required");
        }
        if (latitude < -90 || latitude > 90) {
            throw new BadRequestException("Latitude must be between -90 and 90");
        }
        if (longitude < -180 || longitude > 180) {
            throw new BadRequestException("Longitude must be between -180 and 180");
        }
    }

    /* --------------------------- S4-F10 dashboard --------------------------- */

    public LocationAnalyticsDTO getAnalytics(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new BadRequestException("startDate and endDate are required");
        }
        if (startDate.isAfter(endDate)) {
            throw new BadRequestException("startDate must be before or equal to endDate");
        }

        LocalDateTime startLdt = startDate.atStartOfDay();
        LocalDateTime endLdt = endDate.atTime(LocalTime.MAX);
        Instant startInstant = startLdt.toInstant(ZoneOffset.UTC);
        Instant endInstant = endLdt.toInstant(ZoneOffset.UTC);

        long totalTrackingPoints = 0L;
        Set<String> drivers = new HashSet<>();
        List<Map<String, Object>> geographicCoverage = new ArrayList<>();
        Map<Integer, Long> hourCounts = new LinkedHashMap<>();

        // Cassandra aggregate (best-effort)
        LocationTrackingRepository trackingRepo = trackingRepoProvider.getIfAvailable();
        if (trackingRepo != null) {
            try {
                Iterable<LocationTrackingEvent> rows = trackingRepo.findAll();
                for (LocationTrackingEvent row : rows) {
                    if (row == null || row.getTimestamp() == null) continue;
                    if (row.getTimestamp().isBefore(startInstant) || row.getTimestamp().isAfter(endInstant)) continue;

                    LocationTrackingDTO dto = cassandraRowAdapter.adapt(row);
                    if (dto == null) continue;

                    totalTrackingPoints++;
                    if (dto.getDriverId() != null) drivers.add(dto.getDriverId());

                    if (dto.getLatitude() != null && dto.getLongitude() != null) {
                        Map<String, Object> entry = new HashMap<>();
                        entry.put("driverId", dto.getDriverId());
                        entry.put("latitude", dto.getLatitude());
                        entry.put("longitude", dto.getLongitude());
                        geographicCoverage.add(entry);
                    }

                    int hour = row.getTimestamp().atZone(ZoneOffset.UTC).getHour();
                    hourCounts.merge(hour, 1L, Long::sum);
                }
            } catch (Exception ex) {
                log.warn("Cassandra unavailable for analytics: {}", ex.getMessage());
            }
        } else {
            log.debug("Cassandra repository not available; skipping tracking aggregation");
        }

        // Mongo aggregate (best-effort) — count event documents in range
        LocationEventRepository mongoRepo = locationEventRepoProvider.getIfAvailable();
        if (mongoRepo != null) {
            try {
                List<LocationEvent> all = mongoRepo.findAll();
                for (LocationEvent ev : all) {
                    if (ev == null || ev.getTimestamp() == null) continue;
                    if (ev.getTimestamp().isBefore(startLdt) || ev.getTimestamp().isAfter(endLdt)) continue;
                    Map<String, Object> adapted = mongoDocumentAdapter.adapt(ev);
                    Object did = adapted.get("driverId");
                    if (did != null) drivers.add(String.valueOf(did));
                    int hour = ev.getTimestamp().getHour();
                    hourCounts.merge(hour, 1L, Long::sum);
                }
            } catch (Exception ex) {
                log.warn("Mongo unavailable for analytics: {}", ex.getMessage());
            }
        } else {
            log.debug("Mongo repository not available; skipping event aggregation");
        }

        List<Map<String, Object>> peakHours = hourCounts.entrySet().stream()
                .sorted(Map.Entry.<Integer, Long>comparingByValue().reversed())
                .map(e -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("hour", e.getKey());
                    m.put("count", e.getValue());
                    return m;
                })
                .toList();

        // Pure observability event
        Map<String, Object> details = new HashMap<>();
        details.put("startDate", startDate.toString());
        details.put("endDate", endDate.toString());
        details.put("totalTrackingPoints", totalTrackingPoints);
        details.put("driversTracked", drivers.size());
        publish("DASHBOARD_VIEWED", null, Map.of("details", details));

        return LocationAnalyticsDTO.builder()
                .totalTrackingPoints(totalTrackingPoints)
                .driversTracked(drivers.size())
                .geographicCoverage(geographicCoverage)
                .peakHours(peakHours)
                .build();
    }

    /* --------------------------- S4-F11 record tracking --------------------------- */

    public LocationTrackingDTO recordTracking(String driverId, LocationTrackingRequest request) {
        validateDriverId(driverId);
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }
        validateCoordinates(request.getLatitude(), request.getLongitude());

        UUID trackingId = UUID.randomUUID();
        Instant now = Instant.now();
        boolean success = false;

        LocationTrackingRepository repo = trackingRepoProvider.getIfAvailable();
        if (repo != null) {
            try {
                LocationTrackingEvent row = new LocationTrackingEvent(
                        driverId, now, trackingId,
                        request.getLatitude(), request.getLongitude(), request.getAccuracy(),
                        request.getSpeed(), request.getHeading(), request.getNotes());
                repo.save(row);
                success = true;
            } catch (Exception ex) {
                log.warn("Cassandra unavailable for tracking record: {}", ex.getMessage());
            }
        } else {
            log.warn("Cassandra repository not available; tracking row not persisted for driver {}", driverId);
        }

        Map<String, Object> details = new HashMap<>();
        details.put("trackingId", trackingId.toString());
        details.put("driverId", driverId);
        details.put("latitude", request.getLatitude());
        details.put("longitude", request.getLongitude());
        details.put("accuracy", request.getAccuracy());
        details.put("speed", request.getSpeed());
        details.put("heading", request.getHeading());
        details.put("notes", request.getNotes());
        details.put("success", success);
        publish("TRACKING_RECORDED", driverId, Map.of("details", details));

        return LocationTrackingDTO.builder()
                .trackingId(trackingId)
                .driverId(driverId)
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .accuracy(request.getAccuracy())
                .speed(request.getSpeed())
                .heading(request.getHeading())
                .notes(request.getNotes())
                .timestamp(now)
                .success(success)
                .build();
    }

    /* --------------------------- S4-F12 timeline --------------------------- */

    public List<LocationTrackingDTO> getTimeline(String driverId, Instant startTime, Instant endTime, Integer limit) {
        validateDriverId(driverId);

        LocationTrackingRepository repo = trackingRepoProvider.getIfAvailable();
        if (repo == null) {
            log.warn("Cassandra repository not available; returning empty timeline for driver {}", driverId);
            return List.of();
        }

        try {
            List<LocationTrackingEvent> rows;
            if (startTime != null && endTime != null) {
                rows = repo.findByDriverIdAndTimestampRange(driverId, startTime, endTime);
            } else {
                rows = repo.findByDriverId(driverId);
            }

            List<LocationTrackingDTO> result = new ArrayList<>();
            for (LocationTrackingEvent row : rows) {
                LocationTrackingDTO dto = cassandraRowAdapter.adapt(row);
                if (dto != null) result.add(dto);
            }
            // Ensure DESC order by timestamp regardless of repo behavior
            result.sort(Comparator.comparing(LocationTrackingDTO::getTimestamp,
                    Comparator.nullsLast(Comparator.reverseOrder())));

            int max = (limit == null || limit <= 0) ? result.size() : Math.min(limit, result.size());
            return result.subList(0, max);
        } catch (Exception ex) {
            log.warn("Cassandra unavailable for timeline query: {}", ex.getMessage());
            return List.of();
        }
    }
}
