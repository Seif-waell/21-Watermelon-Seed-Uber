package com.team21.uber.contracts.dto;

/**
 * S1-F3 user → ride aggregate. Returned by ride-service for S1's UserRideSummary.
 */
public record RideSummaryDTO(
        long totalRides,
        long completedRides,
        long cancelledRides,
        Double totalSpent,
        Double averageFare
) {
    public static RideSummaryDTO empty() {
        return new RideSummaryDTO(0, 0, 0, 0.0, 0.0);
    }
}
