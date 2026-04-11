package com.team21.uber.location.repository;

import com.team21.uber.location.model.Delivery;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface DeliveryRepository extends JpaRepository<Delivery, Long>, DeliveryQueryRepository {

    Optional<Delivery> findTopByDriverIdOrderByTimestampDesc(Long driverId);

    List<Delivery> findAllByOrderByTimestampDesc();

    List<Delivery> findByDriverIdAndTimestampBetweenOrderByTimestampAsc(Long driverId, LocalDateTime start, LocalDateTime end);

    List<Delivery> findByTimestampBetweenOrderByTimestampAsc(LocalDateTime start, LocalDateTime end);

    List<Delivery> findByDriverIdOrderByTimestampAsc(Long driverId);

    long countByTimestampBefore(LocalDateTime cutoff);

    @Modifying
    @Transactional
    @Query(value = "DELETE FROM locations WHERE timestamp < :cutoff", nativeQuery = true)
    int deleteExpiredLocations(@Param("cutoff") LocalDateTime cutoff);

}