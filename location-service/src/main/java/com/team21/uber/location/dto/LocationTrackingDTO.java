package com.team21.uber.location.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Slim DTO for tracking-row responses (record + timeline endpoints).
 * Built via the static inner Builder.
 */
public class LocationTrackingDTO {

    private UUID trackingId;
    private String driverId;
    private Double latitude;
    private Double longitude;
    private Double accuracy;
    private Instant timestamp;
    private Boolean success;

    public LocationTrackingDTO() {}

    public static Builder builder() { return new Builder(); }

    public UUID getTrackingId() { return trackingId; }
    public void setTrackingId(UUID trackingId) { this.trackingId = trackingId; }

    public String getDriverId() { return driverId; }
    public void setDriverId(String driverId) { this.driverId = driverId; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public Double getAccuracy() { return accuracy; }
    public void setAccuracy(Double accuracy) { this.accuracy = accuracy; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }

    public Boolean getSuccess() { return success; }
    public void setSuccess(Boolean success) { this.success = success; }

    public static class Builder {
        private final LocationTrackingDTO dto = new LocationTrackingDTO();

        public Builder trackingId(UUID v) { dto.trackingId = v; return this; }
        public Builder driverId(String v) { dto.driverId = v; return this; }
        public Builder latitude(Double v) { dto.latitude = v; return this; }
        public Builder longitude(Double v) { dto.longitude = v; return this; }
        public Builder accuracy(Double v) { dto.accuracy = v; return this; }
        public Builder timestamp(Instant v) { dto.timestamp = v; return this; }
        public Builder success(Boolean v) { dto.success = v; return this; }

        public LocationTrackingDTO build() { return dto; }
    }
}
