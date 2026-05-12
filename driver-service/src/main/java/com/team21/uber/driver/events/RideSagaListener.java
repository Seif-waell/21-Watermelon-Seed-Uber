package com.team21.uber.driver.events;

import com.team21.uber.contracts.events.DriverStatusChangedEvent;
import com.team21.uber.contracts.events.RideCancelledEvent;
import com.team21.uber.contracts.events.RideCompletedEvent;
import com.team21.uber.contracts.events.RidePlacedEvent;
import com.team21.uber.driver.model.Driver;
import com.team21.uber.driver.model.DriverStatus;
import com.team21.uber.driver.repository.DriverRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * M3 §4 driver consumer of ride.events:
 *  - ride.placed     → flip driver to BUSY (no-op if already BUSY — concurrency guard)
 *  - ride.completed  → flip driver back to AVAILABLE
 *  - ride.cancelled  → flip driver back to AVAILABLE
 *
 * Idempotency per §2.11: state-check before mutate; duplicate deliveries cause no harm.
 */
@Component
public class RideSagaListener {

    private static final Logger log = LoggerFactory.getLogger(RideSagaListener.class);

    private final DriverRepository driverRepository;
    private final DriverRabbitPublisher publisher;

    public RideSagaListener(DriverRepository driverRepository, DriverRabbitPublisher publisher) {
        this.driverRepository = driverRepository;
        this.publisher = publisher;
    }

    @RabbitListener(queues = RabbitConfig.DRIVER_RIDE_SAGA_QUEUE)
    public void onRideEvent(Object event) {
        if (event instanceof RidePlacedEvent rp) {
            handleRidePlaced(rp);
        } else if (event instanceof RideCompletedEvent rc) {
            handleRideCompleted(rc);
        } else if (event instanceof RideCancelledEvent rx) {
            handleRideCancelled(rx);
        } else {
            log.warn("driver-service got unexpected payload: {}", event == null ? "null" : event.getClass());
        }
    }

    @Transactional
    void handleRidePlaced(RidePlacedEvent event) {
        if (event.driverId() == null) return;
        Optional<Driver> opt = driverRepository.findById(event.driverId());
        if (opt.isEmpty()) {
            log.warn("ride.placed for unknown driver {}", event.driverId());
            return;
        }
        Driver d = opt.get();
        if (d.getStatus() == DriverStatus.BUSY) {
            log.warn("ride.placed but driver {} already BUSY — idempotent no-op", d.getId());
            return;
        }
        DriverStatus old = d.getStatus();
        d.setStatus(DriverStatus.BUSY);
        driverRepository.save(d);
        publisher.publishStatusChanged(new DriverStatusChangedEvent(
                d.getId(), old == null ? null : old.name(), DriverStatus.BUSY.name()));
    }

    @Transactional
    void handleRideCompleted(RideCompletedEvent event) {
        flipToAvailable(event.driverId(), "ride.completed");
    }

    @Transactional
    void handleRideCancelled(RideCancelledEvent event) {
        flipToAvailable(event.driverId(), "ride.cancelled");
    }

    private void flipToAvailable(Long driverId, String trigger) {
        if (driverId == null) return;
        Optional<Driver> opt = driverRepository.findById(driverId);
        if (opt.isEmpty()) {
            log.warn("{} for unknown driver {}", trigger, driverId);
            return;
        }
        Driver d = opt.get();
        if (d.getStatus() == DriverStatus.AVAILABLE) {
            log.debug("{}: driver {} already AVAILABLE — idempotent no-op", trigger, driverId);
            return;
        }
        DriverStatus old = d.getStatus();
        d.setStatus(DriverStatus.AVAILABLE);
        driverRepository.save(d);
        publisher.publishStatusChanged(new DriverStatusChangedEvent(
                d.getId(), old == null ? null : old.name(), DriverStatus.AVAILABLE.name()));
    }
}
