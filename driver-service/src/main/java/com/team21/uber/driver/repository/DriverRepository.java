package com.team21.uber.driver.repository;

import com.team21.uber.driver.model.Driver;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface DriverRepository extends JpaRepository<Driver, Long> {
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
}