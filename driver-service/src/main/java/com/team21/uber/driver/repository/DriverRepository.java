package com.team21.uber.driver.repository;

import com.team21.uber.driver.model.Driver;
import com.team21.uber.driver.model.DriverStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

@Query(value = """
        SELECT * FROM drivers
        WHERE vehicle_details ->> 'vehicleType' = :type
        AND (:status IS NULL OR status = :status)
        ORDER BY rating DESC
        """, nativeQuery = true)
List<Driver> findByVehicleTypeAndOptionalStatus(
        @Param("type") String type,
        @Param("status") String status
);
}