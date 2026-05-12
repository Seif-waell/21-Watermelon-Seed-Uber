package com.team21.uber.contracts.dto;

/**
 * S2-F3 driver → ride aggregate (also reused by S2-F12 dashboard).
 */
public record DriverRideSummaryDTO(
        long totalRides,
        Double totalEarnings,
        Double averageFare
) {
    public static DriverRideSummaryDTO empty() {
        return new DriverRideSummaryDTO(0, 0.0, 0.0);
    }
}
