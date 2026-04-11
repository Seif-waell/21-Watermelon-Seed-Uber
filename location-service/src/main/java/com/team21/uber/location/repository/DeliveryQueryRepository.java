package com.team21.uber.location.repository;

public interface DeliveryQueryRepository {

    boolean driverExists(Long driverId);

    String findDriverName(Long driverId);

    String findDriverStatus(Long driverId);
}