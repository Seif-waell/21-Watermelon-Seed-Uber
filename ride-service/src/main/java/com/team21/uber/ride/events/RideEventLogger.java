package com.team21.uber.ride.events;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Component
public class RideEventLogger {

    private final MongoTemplate mongo;

    public RideEventLogger(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    public void logAnalyticsViewed(LocalDate startDate, LocalDate endDate) {

        Map<String, Object> event = new HashMap<>();
        event.put("type", "ANALYTICS_VIEWED");
        event.put("startDate", startDate.toString());
        event.put("endDate", endDate.toString());
        event.put("timestamp", LocalDateTime.now());

        mongo.insert(event, "ride_events");
    }
}