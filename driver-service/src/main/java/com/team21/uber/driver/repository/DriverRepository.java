package com.team21.uber.driver.repository;

import com.team21.uber.driver.model.Driver;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DriverRepository extends JpaRepository<Driver, Long> {
    @Query(value = """
    SELECT d.id, d.name, d.rating, COUNT(r.id) as total_rides
    FROM drivers d
    LEFT JOIN rides r ON d.id = r.driver_id AND r.status = 'COMPLETED'
    GROUP BY d.id, d.name, d.rating
    ORDER BY d.rating DESC
    LIMIT :limit
""", nativeQuery = true)
    List<Object[]> findTopRatedDrivers(@Param("limit") int limit);
}