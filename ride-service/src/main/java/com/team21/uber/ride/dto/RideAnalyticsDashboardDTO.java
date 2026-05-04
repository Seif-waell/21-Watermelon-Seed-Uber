package com.team21.uber.ride.dto;
import java.util.Map;

public class RideAnalyticsDashboardDTO {

    private long totalRides;
    private double totalRevenue;
    private double averageRideFare;
    private double completionRate;
    private Map<String, Long> ridesByStatus;

    private RideAnalyticsDashboardDTO() {}

    public long getTotalRides() { return totalRides; }
    public double getTotalRevenue() { return totalRevenue; }
    public double getAverageRideFare() { return averageRideFare; }
    public double getCompletionRate() { return completionRate; }
    public Map<String, Long> getRidesByStatus() { return ridesByStatus; }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private final RideAnalyticsDashboardDTO dto = new RideAnalyticsDashboardDTO();

        public Builder totalRides(long totalRides) {
            dto.totalRides = totalRides;
            return this;
        }

        public Builder totalRevenue(double totalRevenue) {
            dto.totalRevenue = totalRevenue;
            return this;
        }

        public Builder averageRideFare(double averageRideFare) {
            dto.averageRideFare = averageRideFare;
            return this;
        }

        public Builder completionRate(double completionRate) {
            dto.completionRate = completionRate;
            return this;
        }

        public Builder ridesByStatus(Map<String, Long> ridesByStatus) {
            dto.ridesByStatus = ridesByStatus;
            return this;
        }

        public RideAnalyticsDashboardDTO build() {
            return dto;
        }
    }
}