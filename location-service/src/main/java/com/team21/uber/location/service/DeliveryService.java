package com.team21.uber.location.service;

import com.team21.uber.location.dto.DeliveryRequest;
import com.team21.uber.location.dto.DeliveryResponse;
import com.team21.uber.location.exception.BadRequestException;
import com.team21.uber.location.exception.ResourceNotFoundException;
import com.team21.uber.location.model.Delivery;
import com.team21.uber.location.repository.DeliveryRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DeliveryService {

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
}