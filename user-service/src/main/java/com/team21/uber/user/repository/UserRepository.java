package com.team21.uber.user.repository;


import com.team21.uber.user.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    @Query(value = """
        SELECT 
            u.id,
            u.name,
            COUNT(r.id) AS totalRides,
            SUM(CASE WHEN r.status = 'COMPLETED' THEN 1 ELSE 0 END) AS completedRides,
            SUM(CASE WHEN r.status = 'CANCELLED' THEN 1 ELSE 0 END) AS cancelledRides,
            COALESCE(SUM(CASE WHEN r.status = 'COMPLETED' THEN r.fare ELSE 0 END), 0) AS totalSpent,
            COALESCE(AVG(CASE WHEN r.status = 'COMPLETED' THEN r.fare END), 0) AS averageFare
        FROM users u
        LEFT JOIN rides r ON r.user_id = u.id
        WHERE u.id = :userId
        GROUP BY u.id, u.name
    """, nativeQuery = true)
    List<Object[]> getRideSummaryByUserId(@Param("userId") Long userId);
    }

