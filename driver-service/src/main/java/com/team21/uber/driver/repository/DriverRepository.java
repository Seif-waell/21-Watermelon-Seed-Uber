package com.team21.uber.driver.repository;

import com.team21.uber.driver.model.Driver;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DriverRepository extends JpaRepository<Driver, Long> {
    @Query(value = """
    SELECT role
    FROM users
    WHERE id = :userId
""", nativeQuery = true)
    String getUserRole(Long userId);
}