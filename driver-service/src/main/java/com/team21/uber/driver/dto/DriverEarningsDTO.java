package com.team21.uber.driver.dto;

public class DriverEarningsDTO {

    private Long driverId;
    private String name;
    private Long totalRides;
    private Double totalEarnings;
    private Double averageFare;

    public DriverEarningsDTO(Long driverId, String name, Long totalRides, Double totalEarnings, Double averageFare) {
        this.driverId = driverId;
        this.name = name;
        this.totalRides = totalRides;
        this.totalEarnings = totalEarnings;
        this.averageFare = averageFare;
    }

    public Long getDriverId() { return driverId; }
    public String getName() { return name; }
    public Long getTotalRides() { return totalRides; }
    public Double getTotalEarnings() { return totalEarnings; }
    public Double getAverageFare() { return averageFare; }
}
