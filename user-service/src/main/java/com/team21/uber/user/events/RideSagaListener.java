package com.team21.uber.user.events;

import com.team21.uber.contracts.events.RideCancelledEvent;
import com.team21.uber.contracts.events.RideCompletedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * M3 §3 — consumes ride.completed + ride.cancelled to maintain local user ride stats.
 *
 * Idempotency (§2.11): user-service does not maintain a separate stats table in M3 baseline;
 * the cached S1-F3 summary is rebuilt via Feign on demand. These handlers just audit / hook
 * for future state.
 */
@Component
public class RideSagaListener {

    private static final Logger log = LoggerFactory.getLogger(RideSagaListener.class);

    @RabbitListener(queues = RabbitConfig.USER_RIDE_SAGA_QUEUE)
    public void onRideEvent(Object event) {
        // RabbitMQ routes ride.completed AND ride.cancelled to same queue; dispatch by type.
        if (event instanceof RideCompletedEvent c) {
            log.info("user-service consumed ride.completed: rideId={} userId={} fare={}",
                    c.rideId(), c.userId(), c.fare());
            // TODO: persist completion in user_ride_stats once table exists.
        } else if (event instanceof RideCancelledEvent c) {
            log.info("user-service consumed ride.cancelled: rideId={} userId={} reason={}",
                    c.rideId(), c.userId(), c.reason());
            // TODO: reverse user stats if previously incremented.
        } else {
            log.warn("user-service got unexpected payload class on ride queue: {}",
                    event == null ? "null" : event.getClass().getName());
        }
    }
}
