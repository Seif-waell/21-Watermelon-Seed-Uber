package com.team21.uber.ride.repository;

import com.team21.uber.ride.model.Ride;
import com.team21.uber.ride.model.RideStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RideRepository extends JpaRepository<Ride, Long> {

    boolean existsByUserIdAndStatusIn(Long userId, java.util.List<RideStatus> statuses);
}