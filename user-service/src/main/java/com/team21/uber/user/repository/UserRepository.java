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
        SELECT u.id, u.name, 
               COALESCE(SUM(r.fare), 0) AS total_spent,
               COUNT(r.id) AS ride_count
        FROM users u
        LEFT JOIN rides r 
            ON r.user_id = u.id
            AND r.status = 'COMPLETED'
            AND r.requested_at BETWEEN :startDate AND :endDate
        GROUP BY u.id, u.name
        ORDER BY total_spent DESC
        LIMIT :limit
        """, nativeQuery = true)
        List<Object[]> findTopRidersBySpending(
                @Param("startDate") LocalDateTime startDate,
                @Param("endDate") LocalDateTime endDate,
                @Param("limit") int limit
        );
    }

