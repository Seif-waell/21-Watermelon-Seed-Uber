package com.team21.uber.ride.dto;

import java.util.Map;

public class RideAnalyticsDashboardDTO {

    private long totalRides;
    private double totalRevenue;
    private double averageRideFare;
    private double completionRate;
    private Map<String, Long> ridesByStatus;

    private RideAnalyticsDashboardDTO() {}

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

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private long totalRides;
        private double totalRevenue;
        private double averageRideFare;
        private double completionRate;
        private Map<String, Long> ridesByStatus;

        private Builder() {}

        public Builder totalRides(long totalRides) {
            this.totalRides = totalRides;
            return this;
        }

        public Builder totalRevenue(double totalRevenue) {
            this.totalRevenue = totalRevenue;
            return this;
        }

        public Builder averageRideFare(double averageRideFare) {
            this.averageRideFare = averageRideFare;
            return this;
        }

        public Builder completionRate(double completionRate) {
            this.completionRate = completionRate;
            return this;
        }

        public Builder ridesByStatus(Map<String, Long> ridesByStatus) {
            this.ridesByStatus = ridesByStatus;
            return this;
        }

        public RideAnalyticsDashboardDTO build() {
            RideAnalyticsDashboardDTO dto = new RideAnalyticsDashboardDTO();
            dto.totalRides = this.totalRides;
            dto.totalRevenue = this.totalRevenue;
            dto.averageRideFare = this.averageRideFare;
            dto.completionRate = this.completionRate;
            dto.ridesByStatus = this.ridesByStatus;
            return dto;
        }
    }
}