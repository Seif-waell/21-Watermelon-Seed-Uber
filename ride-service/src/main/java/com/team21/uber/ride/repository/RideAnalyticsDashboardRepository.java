package com.team21.uber.ride.repository;

import com.team21.uber.ride.model.Ride;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface RideAnalyticsDashboardRepository extends JpaRepository<Ride, Long> {

    // Returns [totalRides, totalRevenue, averageRideFare, completedRides]
    @Query(value = """
        SELECT
            COUNT(r.id)                                          AS totalRides,
            COALESCE(SUM(CASE WHEN p.status = 'COMPLETED' THEN p.amount ELSE 0 END), 0) AS totalRevenue,
            COALESCE(AVG(CASE WHEN p.status = 'COMPLETED' THEN p.amount END), 0)         AS averageRideFare,
            COUNT(CASE WHEN r.status = 'COMPLETED' THEN 1 END)  AS completedRides
        FROM rides r
        LEFT JOIN payments p ON p.ride_id = r.id
        WHERE r.requested_at BETWEEN :start AND :end
        """, nativeQuery = true)
    Object[] fetchAggregateSummary(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    // Returns rows of [status, count]
    @Query(value = """
        SELECT r.status, COUNT(r.id) AS cnt
        FROM rides r
        WHERE r.requested_at BETWEEN :start AND :end
        GROUP BY r.status
        """, nativeQuery = true)
    List<Object[]> fetchStatusBreakdown(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);
}
