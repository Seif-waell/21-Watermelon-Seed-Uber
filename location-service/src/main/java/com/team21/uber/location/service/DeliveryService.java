package com.team21.uber.location.service;

import com.team21.uber.location.dto.DeliveryRequest;
import com.team21.uber.location.dto.DeliveryResponse;
import com.team21.uber.location.exception.ResourceNotFoundException;
import com.team21.uber.location.model.Delivery;
import com.team21.uber.location.repository.DeliveryRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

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
        applyRequest(delivery, driverId, request);
        return DeliveryResponse.fromEntity(deliveryRepository.save(delivery));
    }

    @Transactional
    public DeliveryResponse updateDelivery(Long id, DeliveryRequest request) {
        validateRequest(request);
        Delivery delivery = findDelivery(id);
        applyRequest(delivery, delivery.getDriverId(), request);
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

    private void applyRequest(Delivery delivery, Long driverId, DeliveryRequest request) {
        delivery.setDriverId(driverId);
        delivery.setLatitude(request.getLatitude());
        delivery.setLongitude(request.getLongitude());
    }

    private void validateDriverId(Long driverId) {
        if (driverId == null || driverId <= 0) {
            throw new IllegalArgumentException("driverId must be a positive number");
        }
    }

    private void ensureDriverExists(Long driverId) {
        if (!deliveryRepository.driverExists(driverId)) {
            throw new ResourceNotFoundException("Driver not found with id: " + driverId);
        }
    }

    private void validateRequest(DeliveryRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        if (request.getLatitude() == null || request.getLongitude() == null) {
            throw new IllegalArgumentException("latitude and longitude are required");
        }
        validateCoordinates(request.getLatitude(), request.getLongitude());
    }

    private void validateCoordinates(double latitude, double longitude) {
        if (latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("Latitude must be between -90 and 90");
        }
        if (longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("Longitude must be between -180 and 180");
        }
    }
}