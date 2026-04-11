package com.team21.uber.driver.repository;

import com.team21.uber.driver.model.Driver;
import com.team21.uber.driver.model.DriverStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DriverRepository extends JpaRepository<Driver, Long> {

    List<Driver> findByStatusAndRatingBetweenOrderByRatingDesc(
        DriverStatus status,
        Double min,
        Double max
);

List<Driver> findByRatingBetweenOrderByRatingDesc(
        Double min,
        Double max
);
}