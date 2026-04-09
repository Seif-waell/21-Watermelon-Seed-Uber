package com.team21.uber.ride.controller;



import com.team21.uber.ride.model.Ride;
import com.team21.uber.ride.service.RideService;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/rides")
public class RideController {

    private final RideService rideService;

    public RideController(RideService rideService) {
        this.rideService = rideService;
    }

    @GetMapping("/search")
    public List<Ride> searchRides(
            @RequestParam(required = false) String status,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate
    ) {
        return rideService.searchRides(status, startDate, endDate);
    }
    @PostMapping
    public Ride createRide(@RequestBody Ride ride) {
        return rideService.saveRide(ride);
    }
}