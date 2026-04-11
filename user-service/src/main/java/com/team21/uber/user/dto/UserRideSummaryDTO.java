package com.team21.uber.user.dto;

public class UserRideSummaryDTO {

    private Long userId;
    private String name;
    private Integer totalRides;
    private Integer completedRides;
    private Integer cancelledRides;
    private Double totalSpent;
    private Double averageFare;

    public UserRideSummaryDTO(Long userId, String name, Integer totalRides,
                              Integer completedRides, Integer cancelledRides,
                              Double totalSpent, Double averageFare) {
        this.userId = userId;
        this.name = name;
        this.totalRides = totalRides;
        this.completedRides = completedRides;
        this.cancelledRides = cancelledRides;
        this.totalSpent = totalSpent;
        this.averageFare = averageFare;
    }

    public Long getUserId() { return userId; }
    public String getName() { return name; }
    public Integer getTotalRides() { return totalRides; }
    public Integer getCompletedRides() { return completedRides; }
    public Integer getCancelledRides() { return cancelledRides; }
    public Double getTotalSpent() { return totalSpent; }
    public Double getAverageFare() { return averageFare; }
}