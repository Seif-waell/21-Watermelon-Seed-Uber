package com.team21.uber.ride.model;

public enum RideStatus {
    REQUESTED,
    ACCEPTED,
    IN_PROGRESS,
    COMPLETED,        // S3-F4 sets immediately before publishing ride.completed; saga awaits payment
    CANCELLED,
    // M3 saga statuses (spec §0 New Ride Status Values)
    PAYMENT_PENDING,  // payment.initiated consumed → fare locked, charge in flight
    PAID,             // payment.completed consumed → terminal happy-path
    PAYMENT_FAILED,   // payment.failed consumed → publishes ride.cancelled compensation
    REFUNDED          // payment.refunded consumed
}
