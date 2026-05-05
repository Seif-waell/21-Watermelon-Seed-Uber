package com.team21.uber.payment.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Component
public class MongoEventLogger implements EntityObserver {

    private static final Logger log = LoggerFactory.getLogger(MongoEventLogger.class);

    private final PaymentAuditEventRepository repository;

    public MongoEventLogger(PaymentAuditEventRepository repository) {
        this.repository = repository;
    }

    @Override
    public void onEvent(String eventType, Object payload) {
        try {
            Map<String, Object> params = buildParams(eventType, payload);
            MongoEvent event = EventFactory.createEvent(EventType.PAYMENT_AUDIT, params);
            repository.save((PaymentAuditEvent) event);
            log.debug("PaymentAuditEvent persisted: action={} paymentId={}",
                    eventType, params.get("paymentId"));

        } catch (Exception e) {
            log.warn("MongoEventLogger failed to persist event [{}]: {}",
                    eventType, e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> buildParams(String eventType, Object payload) {
        Map<String, Object> params = new HashMap<>();
        params.put("action", eventType);
        params.put("timestamp", LocalDateTime.now());

        if (payload instanceof Map<?, ?> rawMap) {
            Map<String, Object> map = (Map<String, Object>) rawMap;
            params.put("paymentId", map.get("paymentId"));
            params.put("method",    map.get("method"));
            params.put("amount",    map.get("amount"));

            Map<String, Object> details = new HashMap<>(map);
            details.remove("paymentId");
            details.remove("method");
            details.remove("amount");
            params.put("details", details);
        }

        return params;
    }
}