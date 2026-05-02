package com.team21.uber.location.dto;

/**
 * Inbound payload for POST /api/locations/{driverId}/tracking.
 */
public class LocationTrackingRequest {

    private Double latitude;
    private Double longitude;
    private Double accuracy;

    public LocationTrackingRequest() {}

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public Double getAccuracy() { return accuracy; }
    public void setAccuracy(Double accuracy) { this.accuracy = accuracy; }
}
