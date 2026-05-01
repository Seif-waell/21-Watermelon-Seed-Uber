package com.team21.uber.location.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Aggregated dashboard payload combining Mongo + Cassandra signals.
 * Built via the static inner Builder.
 */
public class LocationAnalyticsDTO {

    private long totalTrackingPoints;
    private int driversTracked;
    private List<Map<String, Object>> geographicCoverage = new ArrayList<>();
    private List<Map<String, Object>> peakHours = new ArrayList<>();

    public LocationAnalyticsDTO() {}

    public static Builder builder() { return new Builder(); }

    public long getTotalTrackingPoints() { return totalTrackingPoints; }
    public void setTotalTrackingPoints(long totalTrackingPoints) { this.totalTrackingPoints = totalTrackingPoints; }

    public int getDriversTracked() { return driversTracked; }
    public void setDriversTracked(int driversTracked) { this.driversTracked = driversTracked; }

    public List<Map<String, Object>> getGeographicCoverage() { return geographicCoverage; }
    public void setGeographicCoverage(List<Map<String, Object>> geographicCoverage) { this.geographicCoverage = geographicCoverage; }

    public List<Map<String, Object>> getPeakHours() { return peakHours; }
    public void setPeakHours(List<Map<String, Object>> peakHours) { this.peakHours = peakHours; }

    public static class Builder {
        private final LocationAnalyticsDTO dto = new LocationAnalyticsDTO();

        public Builder totalTrackingPoints(long v) { dto.totalTrackingPoints = v; return this; }
        public Builder driversTracked(int v) { dto.driversTracked = v; return this; }
        public Builder geographicCoverage(List<Map<String, Object>> v) {
            dto.geographicCoverage = v == null ? new ArrayList<>() : v;
            return this;
        }
        public Builder peakHours(List<Map<String, Object>> v) {
            dto.peakHours = v == null ? new ArrayList<>() : v;
            return this;
        }

        public LocationAnalyticsDTO build() { return dto; }
    }
}
