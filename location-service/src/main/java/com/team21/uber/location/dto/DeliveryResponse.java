package com.team21.uber.location.dto;

import com.team21.uber.location.model.Delivery;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

public class DeliveryResponse {

    private Long id;
    private Long driverId;
    private Double latitude;
    private Double longitude;
    private LocalDateTime timestamp;
    private Map<String, Object> metadata;

    public static DeliveryResponse fromEntity(Delivery delivery) {
        DeliveryResponse response = new DeliveryResponse();
        response.setId(delivery.getId());
        response.setDriverId(delivery.getDriverId());
        response.setLatitude(delivery.getLatitude());
        response.setLongitude(delivery.getLongitude());
        response.setTimestamp(delivery.getTimestamp());
        response.setMetadata(delivery.getMetadata() == null ? new HashMap<>() : new HashMap<>(delivery.getMetadata()));
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getDriverId() {
        return driverId;
    }

    public void setDriverId(Long driverId) {
        this.driverId = driverId;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
    }
}