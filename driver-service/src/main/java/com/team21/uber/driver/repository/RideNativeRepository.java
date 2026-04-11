package com.team21.uber.driver.repository;

import com.team21.uber.driver.model.Driver;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface RideNativeRepository extends Repository<Driver, Long> {

    @Query(value = """
            SELECT EXISTS (
                SELECT 1
                FROM rides r
                WHERE r.driver_id = :driverId
                  AND r.status IN ('REQUESTED', 'ACCEPTED', 'IN_PROGRESS')
            )
            """, nativeQuery = true)
    boolean hasActiveRides(@Param("driverId") Long driverId);
}