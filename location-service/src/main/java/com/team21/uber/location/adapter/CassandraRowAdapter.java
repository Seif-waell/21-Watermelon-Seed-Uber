package com.team21.uber.location.adapter;

import com.team21.uber.location.dto.LocationTrackingDTO;
import com.team21.uber.location.model.LocationTrackingEvent;
import org.springframework.stereotype.Component;


@Component
public class CassandraRowAdapter {

    public LocationTrackingDTO adapt(LocationTrackingEvent row) {
        if (row == null) return null;
        return LocationTrackingDTO.builder()
                .trackingId(row.getTrackingId())
                .driverId(row.getDriverId())
                .latitude(row.getLatitude())
                .longitude(row.getLongitude())
                .accuracy(row.getAccuracy())
                .timestamp(row.getTimestamp())
                .build();
    }
}
