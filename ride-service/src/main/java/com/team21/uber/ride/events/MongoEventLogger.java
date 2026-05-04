package com.team21.uber.ride.events;

import com.team21.uber.ride.model.RideEvent;
import com.team21.uber.ride.repository.RideEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

public class MongoEventLogger implements EntityObserver {

    private static final Logger log = LoggerFactory.getLogger(MongoEventLogger.class);

    private final RideEventRepository rideEventRepository;

    public MongoEventLogger(RideEventRepository rideEventRepository) {
        this.rideEventRepository = rideEventRepository;
    }

    @Override
    public void onEvent(String eventType, Object payload) {
        try {
            Map<String, Object> details = new HashMap<>();
            if (payload instanceof Map<?, ?> map) {
                map.forEach((k, v) -> details.put(String.valueOf(k), v));
            } else if (payload != null) {
                details.put("data", payload.toString());
            }

            // rideId is optional for analytics events (no specific ride)
            Long rideId = (Long) details.getOrDefault("rideId", null);

            RideEvent event = new RideEvent(rideId, eventType, LocalDateTime.now(), details);
            rideEventRepository.save(event);
        } catch (Exception e) {
            log.warn("MongoEventLogger failed to persist ride event [{}]: {}", eventType, e.getMessage());
        }
    }
}