package com.team21.uber.driver.controller;

import com.team21.uber.driver.dto.DriverEarningsDTO;
import com.team21.uber.driver.model.Driver;
import com.team21.uber.driver.service.DriverService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/drivers")
public class DriverController {

    private final DriverService driverService;

    public DriverController(DriverService driverService) {
        this.driverService = driverService;
    }

    @PutMapping("/{id}/vehicle")
    public ResponseEntity<?> updateVehicleDetails(@PathVariable Long id,
                                                  @RequestBody Map<String, Object> vehicleDetails) {
        Optional<Driver> optionalDriver = driverService.getDriverById(id);

        if (optionalDriver.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Driver not found");
        }

        Driver updatedDriver = driverService.updateVehicleDetails(optionalDriver.get(), vehicleDetails);
        return ResponseEntity.ok(updatedDriver);
    }
    //S2-F3 START
    @GetMapping("/{id}/earnings")
    public DriverEarningsDTO getDriverEarnings(
            @PathVariable Long id,
            @RequestParam String startDate,
            @RequestParam String endDate
    ){return driverService.getDriverEarnings(
            id,
            LocalDate.parse(startDate).atStartOfDay(),
            LocalDate.parse(endDate).atTime(23, 59, 59)
    );

    }
    //S2-F3 FINISH

}