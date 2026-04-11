package com.team21.uber.ride.dto;

import com.team21.uber.ride.model.RideStop;
import com.team21.uber.ride.model.RideStatus;

import java.util.List;
import java.util.Map;

public class RideDetailsDTO {

    private Long rideId;
    private Long userId;
    private Long driverId;
    private RideStatus status;
    private Double fare;
    private Map<String, Object> metadata;
    private List<RideStop> stops;
    private int totalStops;
    private long completedStops;

    public RideDetailsDTO(Long rideId, Long userId, Long driverId, RideStatus status,
                          Double fare, Map<String, Object> metadata,
                          List<RideStop> stops, int totalStops, long completedStops) {
        this.rideId = rideId;
        this.userId = userId;
        this.driverId = driverId;
        this.status = status;
        this.fare = fare;
        this.metadata = metadata;
        this.stops = stops;
        this.totalStops = totalStops;
        this.completedStops = completedStops;
    }

    public Long getRideId() { return rideId; }
    public Long getUserId() { return userId; }
    public Long getDriverId() { return driverId; }
    public RideStatus getStatus() { return status; }
    public Double getFare() { return fare; }
    public Map<String, Object> getMetadata() { return metadata; }
    public List<RideStop> getStops() { return stops; }
    public int getTotalStops() { return totalStops; }
    public long getCompletedStops() { return completedStops; }
}
