package com.team21.uber.ride.dto;

import java.util.Map;

public class RideAnalyticsDashboardDTO {

    private long totalRides;
    private double totalRevenue;
    private double averageRideFare;
    private double completionRate;
    private Map<String, Long> ridesByStatus;

    public RideAnalyticsDashboardDTO(long totalRides,
                                     double totalRevenue,
                                     double averageRideFare,
                                     double completionRate,
                                     Map<String, Long> ridesByStatus) {
        this.totalRides = totalRides;
        this.totalRevenue = totalRevenue;
        this.averageRideFare = averageRideFare;
        this.completionRate = completionRate;
        this.ridesByStatus = ridesByStatus;
    }

    public long getTotalRides() { return totalRides; }
    public double getTotalRevenue() { return totalRevenue; }
    public double getAverageRideFare() { return averageRideFare; }
    public double getCompletionRate() { return completionRate; }
    public Map<String, Long> getRidesByStatus() { return ridesByStatus; }
}