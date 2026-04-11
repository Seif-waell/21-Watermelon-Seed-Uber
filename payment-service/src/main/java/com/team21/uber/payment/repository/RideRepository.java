package com.team21.uber.payment.repository;

import com.team21.uber.payment.model.Ride;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RideRepository extends JpaRepository<Ride, Long> {
}
