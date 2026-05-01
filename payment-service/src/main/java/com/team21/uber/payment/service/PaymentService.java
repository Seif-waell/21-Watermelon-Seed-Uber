package com.team21.uber.payment.service;

import com.team21.uber.payment.cache.CacheInvalidator;
import com.team21.uber.payment.dto.*;
import com.team21.uber.payment.model.Payment;
import com.team21.uber.payment.model.PaymentCoupon;
import com.team21.uber.payment.model.*;
import com.team21.uber.payment.model.PaymentStatus;
import com.team21.uber.payment.repository.CouponRepository;
import com.team21.uber.payment.repository.PaymentCouponRepository;
import com.team21.uber.payment.repository.PaymentRepository;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.Map;

@Service
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final CouponRepository couponRepository;
    private final PaymentCouponRepository paymentCouponRepository;
    private final CacheInvalidator cacheInvalidator;

    public PaymentService(PaymentRepository paymentRepository,
                          CouponRepository couponRepository,
                          PaymentCouponRepository paymentCouponRepository,
                          CacheInvalidator cacheInvalidator) {
        this.paymentRepository = paymentRepository;
        this.couponRepository = couponRepository;
        this.paymentCouponRepository = paymentCouponRepository;
        this.cacheInvalidator = cacheInvalidator;
    }

    // POST — no cache to evict (new entity)
    public Payment createPayment(Payment payment) {
        if (payment.getStatus() == null)           payment.setStatus(PaymentStatus.PENDING);
        if (payment.getCreatedAt() == null)        payment.setCreatedAt(LocalDateTime.now());
        if (payment.getTransactionDetails() == null) payment.setTransactionDetails(new HashMap<>());
        if (payment.getPaymentCoupons() == null)   payment.setPaymentCoupons(new ArrayList<>());
        return paymentRepository.save(payment);
    }

    // CRUD GET-by-ID — cached
    @Cacheable(value = "payment", key = "#id")
    public Payment getPaymentById(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
    }

    // List — NOT cached per spec
    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }

    // PUT — evict detail + feature caches
    @Caching(evict = {
            @CacheEvict(value = "payment", key = "#id"),
            @CacheEvict(value = "S5-F8",   key = "#id")
    })
    public Payment updatePayment(Long id, Payment updated) {
        Payment existing = getPaymentById(id);
        if (updated.getAmount()             != null) existing.setAmount(updated.getAmount());
        if (updated.getMethod()             != null) existing.setMethod(updated.getMethod());
        if (updated.getStatus()             != null) existing.setStatus(updated.getStatus());
        if (updated.getTransactionDetails() != null) existing.setTransactionDetails(updated.getTransactionDetails());
        Payment saved = paymentRepository.save(existing);
        // wildcard evictions
        cacheInvalidator.evictPattern("payment-service::S5-F1::*");
        cacheInvalidator.evictPattern("payment-service::S5-F3::*");
        cacheInvalidator.evictPattern("payment-service::S5-F6::*");
        cacheInvalidator.evictPattern("payment-service::S5-F9::*");
        return saved;
    }

    // DELETE — evict detail + all feature caches that include this payment
    @Caching(evict = {
            @CacheEvict(value = "payment", key = "#id"),
            @CacheEvict(value = "S5-F8",   key = "#id")
    })
    public void deletePayment(Long id) {
        getPaymentById(id);
        paymentRepository.deleteById(id);
        cacheInvalidator.evictPattern("payment-service::S5-F1::*");
        cacheInvalidator.evictPattern("payment-service::S5-F3::*");
        cacheInvalidator.evictPattern("payment-service::S5-F6::*");
        cacheInvalidator.evictPattern("payment-service::S5-F9::*");
    }

    // S5-F6 — cached report
    @Cacheable(value = "S5-F6", key = "#startDate + ':' + #endDate")
    public RevenueReportDTO getRevenueReport(LocalDateTime startDate, LocalDateTime endDate) {
        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "startDate must not be after endDate");
        }
        Double totalRevenue      = paymentRepository.sumAmountByStatusAndDateRange(PaymentStatus.COMPLETED, startDate, endDate);
        Long   totalTransactions = paymentRepository.countByStatusAndDateRange(PaymentStatus.COMPLETED, startDate, endDate);
        Double refundedAmount    = paymentRepository.sumAmountByStatusAndDateRange(PaymentStatus.REFUNDED, startDate, endDate);
        Long   refundCount       = paymentRepository.countByStatusAndDateRange(PaymentStatus.REFUNDED, startDate, endDate);

        totalRevenue      = (totalRevenue      == null) ? 0.0 : totalRevenue;
        totalTransactions = (totalTransactions == null) ? 0L  : totalTransactions;
        refundedAmount    = (refundedAmount    == null) ? 0.0 : refundedAmount;
        refundCount       = (refundCount       == null) ? 0L  : refundCount;

        Double averagePayment = totalTransactions == 0 ? 0.0 : totalRevenue / totalTransactions;
        return new RevenueReportDTO(totalRevenue, totalTransactions, averagePayment, refundedAmount, refundCount);
    }

    // S5-F5 — write: evict payment detail + coupon detail + S5-F8 + S5-F9
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "payment", key = "#paymentId"),
            @CacheEvict(value = "coupon",  key = "#couponId"),
            @CacheEvict(value = "S5-F8",   key = "#paymentId")
    })
    public PaymentDetailsDTO applyCoupon(Long paymentId, Long couponId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found with id: " + paymentId));

        if (payment.getStatus() != PaymentStatus.PENDING)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot apply coupon to a completed/cancelled payment");

        Coupon coupon = couponRepository.findById(couponId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Coupon not found with id: " + couponId));

        if (!coupon.getActive())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Coupon is not active");
        if (coupon.getExpiryDate().isBefore(LocalDateTime.now()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Coupon has expired");
        if (coupon.getCurrentUses() >= coupon.getMaxUses())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Coupon usage limit reached");
        if (paymentCouponRepository.existsByPaymentIdAndCouponId(paymentId, couponId))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Coupon already applied");

        double discount = coupon.getDiscountType() == DiscountType.PERCENTAGE
                ? payment.getAmount() * coupon.getDiscountValue() / 100.0
                : coupon.getDiscountValue();
        if (discount > payment.getAmount()) discount = payment.getAmount();

        PaymentCoupon paymentCoupon = new PaymentCoupon();
        paymentCoupon.setPayment(payment);
        paymentCoupon.setCoupon(coupon);
        paymentCoupon.setDiscountApplied(discount);
        paymentCoupon.setAppliedAt(LocalDateTime.now());

        coupon.setCurrentUses(coupon.getCurrentUses() + 1);
        paymentCouponRepository.save(paymentCoupon);
        couponRepository.save(coupon);

        // wildcard: S5-F9 ranks coupons by usage — must refresh
        cacheInvalidator.evictPattern("payment-service::S5-F9::*");

        return toDTO(paymentRepository.findById(paymentId).get());
    }

    // S5-F3 — cached DTO
    @Cacheable(value = "S5-F3", key = "#userId")
    public UserPaymentSummaryDTO getUserPaymentSummary(Long userId) {
        if (paymentRepository.countUsersById(userId) == 0)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");

        List<Object[]> rows = paymentRepository.getCompletedPaymentsByMethod(userId);
        Map<String, Double> methodBreakdown = new LinkedHashMap<>();
        int totalPayment = 0;
        double totalAmount = 0.0;

        for (Object[] row : rows) {
            String method = (String) row[0];
            long   count  = ((Number) row[1]).longValue();
            double sum    = ((Number) row[2]).doubleValue();
            methodBreakdown.put(method, sum);
            totalPayment += count;
            totalAmount  += sum;
        }
        return new UserPaymentSummaryDTO(userId, totalPayment, totalAmount, methodBreakdown);
    }

    // S5-F2 — write: evict detail + report caches
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "payment", key = "#id"),
            @CacheEvict(value = "S5-F8",   key = "#id")
    })
    public Payment processRefund(Long id, String reason) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));

        if (payment.getStatus() != PaymentStatus.COMPLETED)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only COMPLETED payments can be refunded");

        payment.setStatus(PaymentStatus.REFUNDED);
        Map<String, Object> details = payment.getTransactionDetails();
        if (details == null) details = new HashMap<>();
        details.put("refundReason", reason);
        details.put("refundedAt", LocalDateTime.now().toString());
        payment.setTransactionDetails(details);
        Payment saved = paymentRepository.save(payment);

        // wildcard: F3 summary and F6 report totals change on refund
        cacheInvalidator.evictPattern("payment-service::S5-F3::*");
        cacheInvalidator.evictPattern("payment-service::S5-F6::*");
        return saved;
    }

    // S5-F1 — cached search
    @Cacheable(value = "S5-F1", key = "#status + ':' + #start + ':' + #end")
    public List<Payment> searchPayments(String status, LocalDateTime start, LocalDateTime end) {
        return paymentRepository.searchByStatusAndDateRange(status, start, end);
    }

    // S5-F7 — write: evict detail + report caches
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "payment", key = "#id"),
            @CacheEvict(value = "S5-F8",   key = "#id")
    })
    public Payment retryPayment(Long id) {
        Payment payment = getPaymentById(id);

        if (payment.getStatus() != PaymentStatus.FAILED)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only failed payments can be retried. Current status: " + payment.getStatus());

        payment.setStatus(PaymentStatus.COMPLETED);
        Map<String, Object> transactionDetails = payment.getTransactionDetails();
        if (transactionDetails == null) transactionDetails = new HashMap<>();

        Object retryAttemptObj = transactionDetails.get("retryAttempt");
        int currentRetryAttempt = retryAttemptObj instanceof Number ? ((Number) retryAttemptObj).intValue() : 0;
        transactionDetails.put("retryAttempt", currentRetryAttempt + 1);
        transactionDetails.put("gatewayResponse", "approved");
        payment.setTransactionDetails(transactionDetails);
        Payment saved = paymentRepository.save(payment);

        // retry makes a FAILED → COMPLETED, affects revenue report and summary
        cacheInvalidator.evictPattern("payment-service::S5-F3::*");
        cacheInvalidator.evictPattern("payment-service::S5-F6::*");
        return saved;
    }

    // S5-F8 — cached relationship DTO
    @Cacheable(value = "S5-F8", key = "#paymentId")
    @Transactional(readOnly = true)
    public PaymentDetailsDTO getPaymentDetails(Long paymentId) {
        Payment payment = paymentRepository.findByIdWithCoupons(paymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));

        List<AppliedCouponDTO> appliedCoupons = new ArrayList<>();
        double totalDiscount = 0.0;

        List<PaymentCoupon> paymentCoupons = payment.getPaymentCoupons();
        if (paymentCoupons != null && !paymentCoupons.isEmpty()) {
            appliedCoupons = paymentCoupons.stream()
                    .map(pc -> new AppliedCouponDTO(
                            pc.getCoupon().getCode(),
                            pc.getCoupon().getDiscountType(),
                            pc.getDiscountApplied(),
                            pc.getAppliedAt()))
                    .collect(Collectors.toList());
            totalDiscount = paymentCoupons.stream().mapToDouble(PaymentCoupon::getDiscountApplied).sum();
        }

        double finalAmount = payment.getAmount() - totalDiscount;
        return new PaymentDetailsDTO(payment.getId(), payment.getRideId(), payment.getUserId(),
                payment.getAmount(), payment.getMethod(), payment.getStatus(),
                payment.getTransactionDetails(), appliedCoupons, totalDiscount, finalAmount);
    }

    // S5-F4 — write: evict detail + report caches
    @Transactional
    public PaymentDetailsDTO processPaymentForRide(Long rideId, PaymentRequestDTO request) {
        String rideStatus = paymentRepository.findRideStatusById(rideId);
        if (rideStatus == null)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ride not found with id: " + rideId);
        if (!rideStatus.equals("COMPLETED"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ride is not completed. Current status: " + rideStatus);
        if (paymentRepository.existsByRideIdAndStatus(rideId, PaymentStatus.COMPLETED))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "already paid");

        Payment payment = paymentRepository.findByRideIdNative(rideId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment record not found for ride: " + rideId));

        Map<String, Object> details = new HashMap<>();
        details.put("method", request.getMethod());
        details.put("gatewayResponse", "APPROVED");
        details.put("receiptUrl", "https://receipt.example.com/" + payment.getId());
        if (request.getCardLastFour() != null) details.put("cardLastFour", request.getCardLastFour());

        String transactionDetailsJson;
        try {
            transactionDetailsJson = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(details);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to serialize transaction details");
        }

        int updated = paymentRepository.processPaymentNative(rideId, request.getMethod(), transactionDetailsJson);
        if (updated == 0)
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Payment update failed");

        Payment saved = paymentRepository.findById(payment.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));

        // evict after successful write
        cacheInvalidator.evictPattern("payment-service::payment::" + saved.getId());
        cacheInvalidator.evictPattern("payment-service::S5-F6::*");
        cacheInvalidator.evictPattern("payment-service::S5-F3::" + saved.getUserId());

        return new PaymentDetailsDTO(saved.getId(), saved.getRideId(), saved.getUserId(),
                saved.getAmount(), saved.getMethod(), saved.getStatus(),
                saved.getTransactionDetails(), new ArrayList<>(), 0.0, saved.getAmount());
    }

    private PaymentDetailsDTO toDTO(Payment payment) {
        double totalDiscount = payment.getPaymentCoupons().stream().mapToDouble(PaymentCoupon::getDiscountApplied).sum();
        double finalAmount   = payment.getAmount() - totalDiscount;
        List<AppliedCouponDTO> coupons = payment.getPaymentCoupons().stream()
                .map(pc -> new AppliedCouponDTO(pc.getCoupon().getCode(), pc.getCoupon().getDiscountType(),
                        pc.getDiscountApplied(), pc.getAppliedAt()))
                .toList();
        return new PaymentDetailsDTO(payment.getId(), payment.getRideId(), payment.getUserId(),
                payment.getAmount(), payment.getMethod(), payment.getStatus(),
                payment.getTransactionDetails(), coupons, totalDiscount, finalAmount);
    }

    @RestControllerAdvice
    public class GlobalExceptionHandler {
        @ExceptionHandler(ResponseStatusException.class)
        public ResponseEntity<Map<String, String>> handleResponseStatusException(ResponseStatusException ex) {
            return ResponseEntity.status(ex.getStatusCode()).body(Map.of("message", ex.getReason()));
        }
    }
}