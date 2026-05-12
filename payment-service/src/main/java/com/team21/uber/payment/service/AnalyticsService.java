package com.team21.uber.payment.service;

import com.team21.uber.payment.dto.VehicleTypeRevenueDTO;
import com.team21.uber.payment.events.EventFactory;
import com.team21.uber.payment.events.EventType;
import com.team21.uber.payment.events.PaymentAuditEvent;
import com.team21.uber.payment.events.PaymentAuditEventRepository;
import com.team21.uber.payment.repository.PaymentRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private final PaymentRepository           paymentRepository;
    private final PaymentAuditEventRepository auditRepository;
    // M3 Feign clients for vehicleType enrichment (rides + drivers tables now elsewhere).
    private final org.springframework.beans.factory.ObjectProvider<com.team21.uber.contracts.client.RideServiceClient>   rideClientProvider;
    private final org.springframework.beans.factory.ObjectProvider<com.team21.uber.contracts.client.DriverServiceClient> driverClientProvider;

    public AnalyticsService(PaymentRepository paymentRepository,
                            PaymentAuditEventRepository auditRepository,
                            org.springframework.beans.factory.ObjectProvider<com.team21.uber.contracts.client.RideServiceClient> rideClientProvider,
                            org.springframework.beans.factory.ObjectProvider<com.team21.uber.contracts.client.DriverServiceClient> driverClientProvider) {
        this.paymentRepository   = paymentRepository;
        this.auditRepository     = auditRepository;
        this.rideClientProvider  = rideClientProvider;
        this.driverClientProvider = driverClientProvider;
    }

    // ─── S5-F10 ──────────────────────────────────────────────────────────────
    //
    // Public entry-point called by the controller.
    // Audit logging happens HERE, outside the @Cacheable method, so it fires on
    // every request — including cache hits (spec §10.5.1-f).
    //
    public List<VehicleTypeRevenueDTO> getFareRevenueByVehicleType(LocalDate startDate,
                                                                   LocalDate endDate) {
        // (a) 400 if startDate is after endDate
        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "startDate must not be after endDate");
        }

        // (f) Audit log — always written, even on cache hits
        Map<String, Object> params = new HashMap<>();
        params.put("id",        null);
        params.put("action",    "ANALYTICS_VIEWED");
        params.put("timestamp", LocalDateTime.now());
        params.put("feature",   "S5-F10");
        params.put("startDate", startDate.toString());
        params.put("endDate",   endDate.toString());

        PaymentAuditEvent auditEvent = (PaymentAuditEvent) EventFactory.createEvent(EventType.PAYMENT_AUDIT, params);
        auditRepository.save(auditEvent);

        // Delegate to the cached layer (10-min TTL via CacheConfig "S5-F10")
        return cachedFareRevenueByVehicleType(startDate, endDate);
    }

    // ─── Cached layer ─────────────────────────────────────────────────────────
    //
    // Key  : "S5-F10::<startDate>:<endDate>"
    // Cache: "S5-F10" → 10-min TTL declared in CacheConfig
    //
    @Cacheable(value = "S5-F10", key = "#startDate + ':' + #endDate")
    @Transactional(readOnly = true)
    public List<VehicleTypeRevenueDTO> cachedFareRevenueByVehicleType(LocalDate startDate,
                                                                      LocalDate endDate) {
        // (b) Expand LocalDate to fully-closed timestamp window
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end   = endDate.atTime(LocalTime.of(23, 59, 59, 999_000_000));

        // M3 S5-F10 — fetch local payment rows (cap 100), then enrich vehicleType per ride via
        // Feign → ride-service (driverId) + driver-service (vehicleType). Group locally.
        List<Object[]> rows = paymentRepository.findCompletedPaymentsInRange(start, end);
        if (rows.isEmpty()) return List.of();

        var rideClient = rideClientProvider.getIfAvailable();
        var driverClient = driverClientProvider.getIfAvailable();

        // Aggregate per vehicleType.
        Map<String, double[]> totals = new HashMap<>();   // [surge, base, total]
        Map<String, java.util.Set<Long>> rideIds = new HashMap<>();

        for (Object[] row : rows) {
            Long rideId = ((Number) row[0]).longValue();
            double amount = ((Number) row[1]).doubleValue();
            double surge  = row[2] != null ? ((Number) row[2]).doubleValue() : amount * 0.15;
            double base   = amount - surge;

            String vehicleType = "UNKNOWN";
            if (rideClient != null && driverClient != null) {
                try {
                    com.team21.uber.contracts.dto.RideDTO ride = rideClient.getRide(rideId);
                    if (ride != null && ride.driverId() != null) {
                        try {
                            com.team21.uber.contracts.dto.DriverDTO d = driverClient.getDriver(ride.driverId());
                            if (d != null && d.vehicleDetails() != null) {
                                Object vt = d.vehicleDetails().get("vehicleType");
                                if (vt != null) vehicleType = vt.toString();
                            }
                        } catch (feign.FeignException ignored) {}
                    }
                } catch (feign.FeignException ignored) {}
            }

            double[] agg = totals.computeIfAbsent(vehicleType, k -> new double[]{0.0, 0.0, 0.0});
            agg[0] += surge;
            agg[1] += base;
            agg[2] += amount;
            rideIds.computeIfAbsent(vehicleType, k -> new java.util.HashSet<>()).add(rideId);
        }

        return totals.entrySet().stream()
                .map(e -> VehicleTypeRevenueDTO.builder()
                        .vehicleType     (e.getKey())
                        .surgeFeeRevenue (e.getValue()[0])
                        .baseFareRevenue (e.getValue()[1])
                        .totalRevenue    (e.getValue()[2])
                        .rideCount       ((long) rideIds.get(e.getKey()).size())
                        .build())
                .collect(Collectors.toList());
    }
}