package com.team21.uber.location.repository;

import com.team21.uber.location.model.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeliveryRepository extends JpaRepository<Delivery, Long>, DeliveryQueryRepository {

    Optional<Delivery> findTopByDriverIdOrderByTimestampDesc(Long driverId);

    List<Delivery> findAllByOrderByTimestampDesc();
}