package com.team21.uber.driver.repository;

import com.team21.uber.driver.model.Driver;
import com.team21.uber.driver.model.DriverStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.time.LocalDateTime;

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
            DriverStatus status,
            Double min,
            Double max
    );

    List<Driver> findByRatingBetweenOrderByRatingDesc(
            Double min,
            Double max
    );

    @Query(value = """
        SELECT COUNT(*) AS total_rides,
               COALESCE(SUM(fare), 0),
               COALESCE(AVG(fare), 0)
        FROM rides
        WHERE driver_id = :driverId
          AND status = 'COMPLETED'
          AND completed_at BETWEEN :startDate AND :endDate
    """, nativeQuery = true)
    List<Object[]> getDriverEarnings(
            @Param("driverId") Long driverId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    @Query(value = """
        SELECT d.id, d.name, d.rating, COUNT(r.id) as total_rides
        FROM drivers d
        LEFT JOIN rides r ON d.id = r.driver_id AND r.status = 'COMPLETED'
        GROUP BY d.id, d.name, d.rating
        ORDER BY d.rating DESC
        LIMIT :limit
    """, nativeQuery = true)
    List<Object[]> findTopRatedDrivers(@Param("limit") int limit);

    @Query(value = """
        SELECT role
        FROM users
        WHERE id = :userId
    """, nativeQuery = true)
    String getUserRole(@Param("userId") Long userId);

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
    """, nativeQuery = true)
    List<Driver> findByVehicleTypeAndOptionalStatus(
            @Param("type") String type,
            @Param("status") String status
    );
}