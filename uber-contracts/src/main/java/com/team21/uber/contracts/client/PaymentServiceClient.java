package com.team21.uber.contracts.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@FeignClient(name = "payment-service", url = "${feign.payment-service.url}")
public interface PaymentServiceClient {

    // S1-F6 — per-user total
    @GetMapping("/api/payments/user/{userId}/total")
    BigDecimal getUserPaymentTotal(
            @PathVariable("userId") Long userId,
            @RequestParam("startDate") String startDate,
            @RequestParam("endDate")   String endDate);

    // S1-F6 BONUS B — batch endpoint to remove LIMIT 100 cap
    @PostMapping("/api/payments/users/totals")
    Map<Long, BigDecimal> getUserPaymentTotalsBatch(
            @RequestParam("startDate") String startDate,
            @RequestParam("endDate")   String endDate,
            @RequestBody List<Long> userIds);
}
