package com.team21.uber.ride.dto;

public class DriverRecommendationDTO {

    private Long driverId;
    private String name;
    private String vehicleType;
    private int score;

    private DriverRecommendationDTO() {}

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private final DriverRecommendationDTO dto = new DriverRecommendationDTO();

        public Builder driverId(Long driverId) {
            dto.driverId = driverId;
            return this;
        }

        public Builder name(String name) {
            dto.name = name;
            return this;
        }

        public Builder vehicleType(String vehicleType) {
            dto.vehicleType = vehicleType;
            return this;
        }

        public Builder score(int score) {
            dto.score = score;
            return this;
        }

        public DriverRecommendationDTO build() {
            return dto;
        }
    }

    public Long getDriverId() { return driverId; }
    public String getName() { return name; }
    public String getVehicleType() { return vehicleType; }
    public int getScore() { return score; }
}