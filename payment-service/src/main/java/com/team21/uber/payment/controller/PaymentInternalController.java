package com.team21.uber.payment.controller;

import com.team21.uber.payment.repository.PaymentRepository;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * M3 §3 S1-F6 — per-user payment total endpoints.
 * `/total` is single-user; `/users/totals` is BONUS B batch (removes §2.12 LIMIT 100 cap).
 */
@RestController
@RequestMapping("/api/payments")
public class PaymentInternalController {

    private final PaymentRepository paymentRepository;

    public PaymentInternalController(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @GetMapping("/user/{userId}/total")
    public BigDecimal getUserPaymentTotal(
            @PathVariable Long userId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        LocalDateTime start = parseStart(startDate);
        LocalDateTime end   = parseEnd(endDate);
        Double total = paymentRepository.sumUserAmountInRange(userId, start, end);
        return BigDecimal.valueOf(total == null ? 0.0 : total);
    }

    /**
     * BONUS B — batch totals. POST body = list of userIds. Returns Map<userId, total>.
     * Any user with no matching payments is included with 0.
     */
    @PostMapping("/users/totals")
    public Map<Long, BigDecimal> getUserPaymentTotalsBatch(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestBody List<Long> userIds) {
        Map<Long, BigDecimal> out = new HashMap<>();
        if (userIds == null || userIds.isEmpty()) return out;
        // Seed every requested user with zero so missing-data users still get an entry.
        for (Long id : userIds) out.put(id, BigDecimal.ZERO);

        LocalDateTime start = parseStart(startDate);
        LocalDateTime end   = parseEnd(endDate);
        for (Object[] row : paymentRepository.sumPerUserInRange(userIds, start, end)) {
            Long uid = ((Number) row[0]).longValue();
            double amt = ((Number) row[1]).doubleValue();
            out.put(uid, BigDecimal.valueOf(amt));
        }
        return out;
    }

    // ── Helpers (mirror RideInternalController) ──────────────────────

    private static final LocalDateTime SENTINEL_MIN = LocalDateTime.of(1970, 1, 1, 0, 0);
    private static final LocalDateTime SENTINEL_MAX = LocalDateTime.of(2099, 12, 31, 23, 59, 59);

    private LocalDateTime parseStart(String s) {
        if (s == null || s.isBlank()) return SENTINEL_MIN;
        return LocalDate.parse(s.length() >= 10 ? s.substring(0, 10) : s).atStartOfDay();
    }

    private LocalDateTime parseEnd(String s) {
        if (s == null || s.isBlank()) return SENTINEL_MAX;
        return LocalDate.parse(s.length() >= 10 ? s.substring(0, 10) : s).atTime(LocalTime.MAX);
    }
}
