package com.team21.uber.location.service;

import com.team21.uber.location.adapter.CassandraRowAdapter;
import com.team21.uber.location.adapter.MongoDocumentAdapter;
import com.team21.uber.location.dto.LocationAnalyticsDTO;
import com.team21.uber.location.dto.LocationTrackingDTO;
import com.team21.uber.location.events.LocationEvent;
import com.team21.uber.location.events.LocationEventRepository;
import com.team21.uber.location.model.LocationTrackingEvent;
import com.team21.uber.location.repository.LocationTrackingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cache.annotation.Cacheable;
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

@Service
public class LocationAnalyticsAggregator {

    private static final Logger log = LoggerFactory.getLogger(LocationAnalyticsAggregator.class);

    private final ObjectProvider<LocationEventRepository> locationEventRepoProvider;
    private final ObjectProvider<LocationTrackingRepository> trackingRepoProvider;
    private final MongoDocumentAdapter mongoDocumentAdapter;
    private final CassandraRowAdapter cassandraRowAdapter;

    public LocationAnalyticsAggregator(ObjectProvider<LocationEventRepository> locationEventRepoProvider,
                                       ObjectProvider<LocationTrackingRepository> trackingRepoProvider,
                                       MongoDocumentAdapter mongoDocumentAdapter,
                                       CassandraRowAdapter cassandraRowAdapter) {
        this.locationEventRepoProvider = locationEventRepoProvider;
        this.trackingRepoProvider = trackingRepoProvider;
        this.mongoDocumentAdapter = mongoDocumentAdapter;
        this.cassandraRowAdapter = cassandraRowAdapter;
    }

    @Cacheable(cacheNames = "report-10m", key = "'analytics:' + #startDate + ':' + #endDate")
    public LocationAnalyticsDTO aggregateAnalytics(LocalDate startDate, LocalDate endDate) {
        LocalDateTime startLdt = startDate.atStartOfDay();
        LocalDateTime endLdt = endDate.atTime(LocalTime.MAX);
        Instant startInstant = startLdt.toInstant(ZoneOffset.UTC);
        Instant endInstant = endLdt.toInstant(ZoneOffset.UTC);

        long totalTrackingPoints = 0L;
        Set<String> drivers = new HashSet<>();
        List<Map<String, Object>> geographicCoverage = new ArrayList<>();
        Map<Integer, Long> hourCounts = new LinkedHashMap<>();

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
        }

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

        return LocationAnalyticsDTO.builder()
                .totalTrackingPoints(totalTrackingPoints)
                .driversTracked(drivers.size())
                .geographicCoverage(geographicCoverage)
                .peakHours(peakHours)
                .build();
    }

    @Cacheable(cacheNames = "dto-10m",
            key = "'timeline:' + #driverId + ':' + #startTime + ':' + #endTime + ':' + #limit")
    public List<LocationTrackingDTO> aggregateTimeline(String driverId, Instant startTime, Instant endTime, Integer limit) {
        LocationTrackingRepository repo = trackingRepoProvider.getIfAvailable();
        if (repo == null) return List.of();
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
            result.sort(Comparator.comparing(LocationTrackingDTO::getTimestamp,
                    Comparator.nullsLast(Comparator.reverseOrder())));
            int max = (limit == null || limit <= 0) ? result.size() : Math.min(limit, result.size());
            return new ArrayList<>(result.subList(0, max));
        } catch (Exception ex) {
            log.warn("Cassandra unavailable for timeline: {}", ex.getMessage());
            return List.of();
        }
    }
}
