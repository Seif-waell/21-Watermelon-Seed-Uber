package com.team21.uber.location.service;

import com.team21.uber.location.dto.*;
import com.team21.uber.location.exception.BadRequestException;
import com.team21.uber.location.exception.ResourceNotFoundException;
import com.team21.uber.location.model.Delivery;
import com.team21.uber.location.repository.DeliveryRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Service
public class DeliveryService {

    private static final String AVAILABLE_STATUS = "AVAILABLE";

    private final DeliveryRepository deliveryRepository;

    public DeliveryService(DeliveryRepository deliveryRepository) {
        this.deliveryRepository = deliveryRepository;
    }

    public List<DeliveryResponse> getAllDeliveries() {
        return deliveryRepository.findAll(Sort.by(Sort.Direction.DESC, "timestamp"))
                .stream()
                .map(DeliveryResponse::fromEntity)
                .toList();
    }

    public DeliveryResponse getDelivery(Long id) {
        return DeliveryResponse.fromEntity(findDelivery(id));
    }

    @Transactional
    public DeliveryResponse createDeliveryForDriver(Long driverId, DeliveryRequest request) {
        validateDriverId(driverId);
        ensureDriverExists(driverId);
        validateRequest(request);

        Delivery delivery = new Delivery();
        applyRequest(delivery, driverId, request, false);
        return DeliveryResponse.fromEntity(deliveryRepository.save(delivery));
    }

    @Transactional
    public DeliveryResponse updateDelivery(Long id, DeliveryRequest request) {
        validateRequest(request);
        Delivery delivery = findDelivery(id);
        applyRequest(delivery, delivery.getDriverId(), request, true);
        return DeliveryResponse.fromEntity(deliveryRepository.save(delivery));
    }

    @Transactional
    public void deleteDelivery(Long id) {
        deliveryRepository.delete(findDelivery(id));
    }

    public DeliveryResponse getLatestDelivery(Long driverId) {
        validateDriverId(driverId);
        ensureDriverExists(driverId);
        Delivery delivery = deliveryRepository.findTopByDriverIdOrderByTimestampDesc(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("No locations found for driver id: " + driverId));
        return DeliveryResponse.fromEntity(delivery);
    }

    public List<NearbyDeliveryDTO> findNearbyDeliveries(double latitude, double longitude, double radiusKm) {
        validateCoordinates(latitude, longitude);
        if (radiusKm < 0) {
            throw new BadRequestException("radiusKm must be greater than or equal to 0");
        }

        return latestLocationsByDriver(deliveryRepository.findAllByOrderByTimestampDesc())
                .stream()
                .filter(location -> AVAILABLE_STATUS.equalsIgnoreCase(deliveryRepository.findDriverStatus(location.getDriverId())))
                .map(location -> toNearbyDto(location, calculateDistanceKm(latitude, longitude, location.getLatitude(), location.getLongitude())))
                .filter(location -> location.getDistanceKm() <= radiusKm)
                .sorted(Comparator.comparing(NearbyDeliveryDTO::getDistanceKm))
                .toList();
    }

    private Delivery findDelivery(Long id) {
        return deliveryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Location not found with id: " + id));
    }

    private void applyRequest(Delivery delivery, Long driverId, DeliveryRequest request, boolean preserveExistingMetadata) {
        delivery.setDriverId(driverId);
        delivery.setLatitude(request.getLatitude());
        delivery.setLongitude(request.getLongitude());
        if (request.getMetadata() != null) {
            delivery.setMetadata(copyMetadata(request.getMetadata()));
        } else if (!preserveExistingMetadata || delivery.getMetadata() == null) {
            delivery.setMetadata(new HashMap<>());
        }
    }

    private void applyRequest(Delivery delivery, Long driverId, DeliveryRequest request, boolean preserveExistingMetadata, LocalDateTime timestamp) {
        delivery.setDriverId(driverId);
        delivery.setLatitude(request.getLatitude());
        delivery.setLongitude(request.getLongitude());
        delivery.setTimestamp(timestamp);
        if (request.getMetadata() != null) {
            delivery.setMetadata(copyMetadata(request.getMetadata()));
        } else if (!preserveExistingMetadata || delivery.getMetadata() == null) {
            delivery.setMetadata(new HashMap<>());
        }
    }

    private void validateLocationRequest(DeliveryRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }

        if (request.getLatitude() == null || request.getLongitude() == null) {
            throw new BadRequestException("latitude and longitude are required");
        }
        validateCoordinates(request.getLatitude(), request.getLongitude());
    }



    private void validateDriverId(Long driverId) {
        if (driverId == null || driverId <= 0) {
            throw new BadRequestException("driverId must be a positive number");
        }
    }

    private void ensureDriverExists(Long driverId) {
        if (!deliveryRepository.driverExists(driverId)) {
            throw new ResourceNotFoundException("Driver not found with id: " + driverId);
        }
    }

    private void validateRequest(DeliveryRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }
        if (request.getLatitude() == null || request.getLongitude() == null) {
            throw new BadRequestException("latitude and longitude are required");
        }
        validateCoordinates(request.getLatitude(), request.getLongitude());
    }

    private void validateCoordinates(double latitude, double longitude) {
        if (latitude < -90 || latitude > 90) {
            throw new BadRequestException("Latitude must be between -90 and 90");
        }
        if (longitude < -180 || longitude > 180) {
            throw new BadRequestException("Longitude must be between -180 and 180");
        }
    }

    private Map<String, Object> copyMetadata(Map<String, Object> metadata) {
        return metadata == null ? new HashMap<>() : new HashMap<>(metadata);
    }
    private void validateText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(fieldName + " must not be blank");
        }
    }

    private void validateOperator(String operator) {
        validateText(operator, "operator");
        List<String> supportedOperators = List.of("eq", "gt", "lt");
        if (!supportedOperators.contains(operator.toLowerCase())) {
            throw new BadRequestException("operator must be one of eq, gt, lt");
        }
    }

    private double parseNumeric(String value, String fieldName) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            throw new BadRequestException(fieldName + " must be numeric");
        }
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new BadRequestException("startDate and endDate are required");
        }

        if (startDate.isAfter(endDate)) {
            throw new BadRequestException("startDate must be before or equal to endDate");
        }
    }

    private double calculateDistanceKm(double sourceLatitude, double sourceLongitude, double targetLatitude, double targetLongitude) {
        double latDifference = targetLatitude - sourceLatitude;
        double lonDifference = targetLongitude - sourceLongitude;
        return Math.sqrt((latDifference * latDifference) + (lonDifference * lonDifference)) * 111;
    }

    private NearbyDeliveryDTO toNearbyDto(Delivery delivery, double distanceKm) {
        NearbyDeliveryDTO dto = new NearbyDeliveryDTO();
        dto.setDriverId(delivery.getDriverId());
        dto.setDriverName(deliveryRepository.findDriverName(delivery.getDriverId()));
        dto.setLatitude(delivery.getLatitude());
        dto.setLongitude(delivery.getLongitude());
        dto.setDistanceKm(distanceKm);
        return dto;
    }
    @Transactional
    public BatchDeliveryResponse createBatch(BatchDeliveryUpdateRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }

        validateDriverId(request.getDriverId());
        ensureDriverExists(request.getDriverId());

        if (request.getLocations() == null || request.getLocations().isEmpty()) {
            throw new BadRequestException("At least one location point is required");
        }

        List<DeliveryResponse> savedLocations = new ArrayList<>();
        LocalDateTime baseTimestamp = LocalDateTime.now();

        for (int index = 0; index < request.getLocations().size(); index++) {
            DeliveryRequest update = request.getLocations().get(index);
            validateLocationRequest(update);

            Delivery delivery = new Delivery();
            applyRequest(delivery, request.getDriverId(), update, false, baseTimestamp.plusSeconds(index));
            savedLocations.add(DeliveryResponse.fromEntity(deliveryRepository.save(delivery)));
        }

        BatchDeliveryResponse response = new BatchDeliveryResponse();
        response.setCount(savedLocations.size());
        response.setLocations(savedLocations);
        return response;
    }

    public List<DeliveryResponse> searchByMetadata(String key, String operator, String value) {
        validateText(key, "key");
        validateText(value, "value");
        validateOperator(operator);

        if (!"eq".equalsIgnoreCase(operator)) {
            parseNumeric(value, "value");
        }

        return deliveryRepository.searchByMetadata(key, operator, value)
                .stream()
                .map(DeliveryResponse::fromEntity)
                .toList();
    }

    public List<DeliveryResponse> getLocationHistory(LocalDate startDate, LocalDate endDate, Long driverId) {
        validateDateRange(startDate, endDate);

        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(LocalTime.MAX);

        List<Delivery> locations;
        if (driverId != null) {
            validateDriverId(driverId);
            ensureDriverExists(driverId);
            locations = deliveryRepository.findByDriverIdAndTimestampBetweenOrderByTimestampAsc(driverId, start, end);
        } else {
            locations = deliveryRepository.findByTimestampBetweenOrderByTimestampAsc(start, end);
        }

        return locations.stream().map(DeliveryResponse::fromEntity).toList();
    }

    private List<Delivery> latestLocationsByDriver(List<Delivery> locations) {
        Map<Long, Delivery> latestByDriver = new LinkedHashMap<>();
        for (Delivery location : locations) {
            if (location.getDriverId() != null && !latestByDriver.containsKey(location.getDriverId())) {
                latestByDriver.put(location.getDriverId(), location);
            }
        }
        return latestByDriver.values().stream().filter(Objects::nonNull).toList();
    }

    @Transactional
    public PurgeResponse purgeOldDeliveries(int olderThanDays) {
        if (olderThanDays < 0) {
            throw new BadRequestException("olderThanDays must be greater than or equal to 0");
        }

        LocalDateTime cutoff = LocalDateTime.now().minusDays(olderThanDays);
        long deletedCount = deliveryRepository.countByTimestampBefore(cutoff);

        if (deletedCount > 0) {
            deliveryRepository.deleteExpiredLocations(cutoff);
        }

        return new PurgeResponse(deletedCount);
    }
}