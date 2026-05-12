package com.team21.uber.contracts.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@FeignClient(name = "location-service", url = "${feign.location-service.url}")
public interface LocationServiceClient {

    @GetMapping("/api/locations/driver/{driverId}/last-known")
    Map<String, Object> getLastKnownLocation(@PathVariable("driverId") Long driverId);
}
