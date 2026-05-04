package com.team21.uber.location.events;

import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Sole construction point for MongoEvent instances in this service.
 * Primary arm LOCATION returns a LocationEvent. Other arms return a LocationEvent
 * envelope so the factory contract holds across services and callers always get a
 * valid MongoEvent.
 */
@Component
public class EventFactory {

    @SuppressWarnings("unchecked")
    public MongoEvent createEvent(EventType type, Map<String, Object> params) {
        if (params == null) params = Map.of();
        switch (type) {
            case LOCATION -> {
                String driverId = stringOf(params.get("driverId"));
                String action = stringOf(params.get("action"));
                Map<String, Object> details = params.containsKey("details")
                        ? (Map<String, Object>) params.get("details")
                        : params;
                return new LocationEvent(driverId, action, details);
            }
            case AUTH, DRIVER, RIDE, PAYMENT_AUDIT -> {
                // location-service only persists LOCATION events natively. Other event types are
                // accepted by the factory contract for cross-service uniformity and fall back to
                // a LocationEvent envelope so callers always get a valid MongoEvent.
                LocationEvent fallback = new LocationEvent(
                        stringOf(params.get("driverId")),
                        stringOf(params.get("action")),
                        params);
                return fallback;
            }
            default -> throw new IllegalArgumentException("Unknown event type: " + type);
        }
    }

    private String stringOf(Object o) {
        return o == null ? null : String.valueOf(o);
    }
}
