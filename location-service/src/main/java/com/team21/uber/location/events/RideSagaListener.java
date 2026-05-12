package com.team21.uber.location.events;

import com.team21.uber.contracts.events.RideCancelledEvent;
import com.team21.uber.contracts.events.RideCompletedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * M3 §3 — location-service consumer for ride lifecycle.
 * Audit-only: ride completion / cancellation closes the location stream for the ride.
 */
@Component
public class RideSagaListener {

    private static final Logger log = LoggerFactory.getLogger(RideSagaListener.class);

    @RabbitListener(queues = RabbitConfig.LOCATION_RIDE_QUEUE)
    public void onRideEvent(Object event) {
        if (event instanceof RideCompletedEvent rc) {
            log.info("location-service consumed ride.completed rideId={} driverId={}",
                    rc.rideId(), rc.driverId());
        } else if (event instanceof RideCancelledEvent rx) {
            log.info("location-service consumed ride.cancelled rideId={} driverId={} reason={}",
                    rx.rideId(), rx.driverId(), rx.reason());
        }
    }
}
