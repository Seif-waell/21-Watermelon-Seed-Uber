package com.team21.uber.payment.service;

import com.team21.uber.payment.dto.*;
import com.team21.uber.payment.cache.CacheInvalidator;
import com.team21.uber.payment.model.Payment;
import com.team21.uber.payment.model.PaymentCoupon;
import com.team21.uber.payment.dto.AppliedCouponDTO;
import com.team21.uber.payment.dto.PaymentDetailsDTO;
import com.team21.uber.payment.model.*;
import com.team21.uber.payment.model.PaymentStatus;
import com.team21.uber.payment.events.EventPublisher;
import com.team21.uber.payment.repository.CouponRepository;
import com.team21.uber.payment.repository.PaymentCouponRepository;
import com.team21.uber.payment.repository.PaymentRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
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
    private final EventPublisher eventPublisher;
    private final CacheInvalidator cacheInvalidator;

    public PaymentService(PaymentRepository paymentRepository,
                          CouponRepository couponRepository,
                          PaymentCouponRepository paymentCouponRepository,
                          EventPublisher eventPublisher,
                          CacheInvalidator cacheInvalidator) {
        this.paymentRepository = paymentRepository;
        this.couponRepository = couponRepository;
        this.paymentCouponRepository = paymentCouponRepository;
        this.eventPublisher = eventPublisher;
        this.cacheInvalidator = cacheInvalidator;
    }

    public Payment createPayment(Payment payment) {
        if (payment.getStatus() == null) {
            payment.setStatus(PaymentStatus.PENDING);
        }
        if (payment.getCreatedAt() == null) {
            payment.setCreatedAt(LocalDateTime.now());
        }
        if (payment.getTransactionDetails() == null) {
            payment.setTransactionDetails(new HashMap<>());
        }
        if (payment.getPaymentCoupons() == null) {
            payment.setPaymentCoupons(new ArrayList<>());
        }

        Payment saved = paymentRepository.save(payment);
        System.out.println("Postgres Save Complete. ID: " + saved.getId() + ", Method: " + saved.getMethod() + ", Status: " + saved.getStatus());

        try {
            if (saved.getMethod() != null && saved.getAmount() != null) {
                Map<String, Object> eventParams = new HashMap<>();
                eventParams.put("paymentId", saved.getId());
                eventParams.put("method", saved.getMethod().name());
                eventParams.put("amount", saved.getAmount());
                // CRITICAL: Ensure the explicit custom date string from your HTTP setup file is forwarded
                eventParams.put("createdAt", saved.getCreatedAt().toString());

                // Use the explicit status (COMPLETED / FAILED) as the action name
                String action = saved.getStatus() != null ? saved.getStatus().name() : "CREATED";

                System.out.println("Triggering Mongo Event Observer. Action: " + action + " for ID: " + saved.getId());
                eventPublisher.notifyObservers(action, eventParams);
            } else {
                System.out.println("Skipped Mongo Event: method or amount was null!");
            }
        } catch (Exception e) {
            System.err.println("CRITICAL ERROR inside event broadcasting: " + e.getMessage());
            e.printStackTrace();
        }

        return saved;
    }

//    public Payment createPayment(Payment payment) {
//        if (payment.getStatus() == null) {
//            payment.setStatus(PaymentStatus.PENDING);
//        }
//        if (payment.getCreatedAt() == null) {
//            payment.setCreatedAt(LocalDateTime.now());
//        }
//        if (payment.getTransactionDetails() == null) {
//            payment.setTransactionDetails(new HashMap<>());
//        }
//        if (payment.getPaymentCoupons() == null) {
//            payment.setPaymentCoupons(new ArrayList<>());
//        }
//        Payment saved = paymentRepository.save(payment);
//        if (saved.getMethod() != null && saved.getAmount() != null){
//            Map<String, Object> eventParams = new HashMap<>();
//            eventParams.put("paymentId", saved.getId());
//            eventParams.put("method", saved.getMethod().name());
//            eventParams.put("amount", saved.getAmount());
//
//            String action = saved.getStatus() != null
//                    ? saved.getStatus().name()
//                    : "CREATED";
//            eventPublisher.notifyObservers(action, eventParams);
//        }
////        Map<String, Object> payload = new HashMap<>();
////        payload.put("paymentId", saved.getId());
////        payload.put("method", saved.getMethod() != null ? saved.getMethod().name() : null);
////        payload.put("amount", saved.getAmount());
////        eventPublisher.notifyObservers("CREATED", payload);
//        return saved;
//    }

    @Cacheable(value = "payment", key = "#id")
    public Payment getPaymentById(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
    }

    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }

    public Payment updatePayment(Long id, Payment updated) {
        Payment existing = getPaymentById(id);
        if (updated.getAmount() != null) {
            existing.setAmount(updated.getAmount());
        }
        if (updated.getMethod() != null) {
            existing.setMethod(updated.getMethod());
        }
        if (updated.getStatus() != null) {
            existing.setStatus(updated.getStatus());
        }
        if (updated.getTransactionDetails() != null) {
            existing.setTransactionDetails(updated.getTransactionDetails());
        }
        Payment saved = paymentRepository.save(existing);
        invalidatePaymentCaches(id);
        return saved;
    }

    public void deletePayment(Long id) {
        Payment payment = getPaymentById(id);
        paymentRepository.deleteById(id);
        Map<String, Object> payload = new HashMap<>();
        payload.put("paymentId", payment.getId());
        payload.put("method", payment.getMethod() != null ? payment.getMethod().name() : null);
        payload.put("amount", payment.getAmount());
        eventPublisher.notifyObservers("PAYMENT_DELETED", payload);
        invalidatePaymentCaches(id);
    }

    @Cacheable(value = "S5-F1", key = "#status + ':' + #start + ':' + #end")
    public List<Payment> searchPayments(String status, LocalDateTime start, LocalDateTime end) {
        return paymentRepository.searchByStatusAndDateRange(status, start, end);
    }

    @Transactional
    public Payment processRefund(Long id, String reason) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only COMPLETED payments can be refunded");
        }
        payment.setStatus(PaymentStatus.REFUNDED);
        Map<String, Object> details = payment.getTransactionDetails();
        if (details == null) details = new HashMap<>();
        details.put("refundReason", reason);
        details.put("refundedAt", LocalDateTime.now().toString());
        payment.setTransactionDetails(details);
        Payment saved = paymentRepository.save(payment);
        Map<String, Object> payload = new HashMap<>();
        payload.put("paymentId", saved.getId());
        payload.put("method", saved.getMethod() != null ? saved.getMethod().name() : null);
        payload.put("amount", saved.getAmount());
        payload.put("refundReason", reason);
        eventPublisher.notifyObservers("REFUNDED", payload);
        invalidatePaymentCaches(id);
        return saved;
    }

    @Cacheable(value = "S5-F3", key = "#userId")
    public UserPaymentSummaryDTO getUserPaymentSummary(Long userId) {
        if (paymentRepository.countUsersById(userId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
        List<Object[]> rows = paymentRepository.getCompletedPaymentsByMethod(userId);
        Map<String, Double> methodBreakdown = new LinkedHashMap<>();
        int totalPayment = 0;
        double totalAmount = 0.0;
        for (Object[] row : rows) {
            String method = (String) row[0];
            long count = ((Number) row[1]).longValue();
            double sum = ((Number) row[2]).doubleValue();
            methodBreakdown.put(method, sum);
            totalPayment += count;
            totalAmount += sum;
        }
        return new UserPaymentSummaryDTO(userId, totalPayment, totalAmount, methodBreakdown);
    }

    @Transactional
    public PaymentDetailsDTO applyCoupon(Long paymentId, Long couponId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found with id: " + paymentId));
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot apply coupon to a completed/cancelled payment");
        }
        Coupon coupon = couponRepository.findById(couponId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Coupon not found with id: " + couponId));
        if (!coupon.getActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Coupon is not active");
        }
        if (coupon.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Coupon has expired");
        }
        if (coupon.getCurrentUses() >= coupon.getMaxUses()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Coupon usage limit reached");
        }
        if (paymentCouponRepository.existsByPaymentIdAndCouponId(paymentId, couponId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Coupon already applied");
        }
        double discount;
        if (coupon.getDiscountType() == DiscountType.PERCENTAGE) {
            discount = payment.getAmount() * coupon.getDiscountValue() / 100.0;
        } else {
            discount = coupon.getDiscountValue();
        }
        if (discount > payment.getAmount()) {
            discount = payment.getAmount();
        }
        PaymentCoupon paymentCoupon = new PaymentCoupon();
        paymentCoupon.setPayment(payment);
        paymentCoupon.setCoupon(coupon);
        paymentCoupon.setDiscountApplied(discount);
        paymentCoupon.setAppliedAt(LocalDateTime.now());
        coupon.setCurrentUses(coupon.getCurrentUses() + 1);
        paymentCouponRepository.save(paymentCoupon);
        couponRepository.save(coupon);
        Map<String, Object> payload = new HashMap<>();
        payload.put("paymentId", payment.getId());
        payload.put("method", payment.getMethod() != null ? payment.getMethod().name() : null);
        payload.put("amount", payment.getAmount());
        payload.put("couponId", couponId);
        payload.put("couponCode", coupon.getCode());
        payload.put("discountApplied", discount);
        eventPublisher.notifyObservers("COUPON_APPLIED", payload);
        invalidatePaymentCaches(paymentId);
        cacheInvalidator.evictPattern("payment-service::coupon::" + couponId);
        cacheInvalidator.evictPattern("payment-service::payment-coupon::*");
        Payment updated = paymentRepository.findById(paymentId).get();
        return toDTO(updated);
    }

    @Cacheable(value = "S5-F6", key = "#startDate + ':' + #endDate")
    public RevenueReportDTO getRevenueReport(LocalDateTime startDate, LocalDateTime endDate) {
        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "startDate must not be after endDate");
        }
        Double totalRevenue = paymentRepository.sumAmountByStatusAndDateRange(PaymentStatus.COMPLETED, startDate, endDate);
        Long totalTransactions = paymentRepository.countByStatusAndDateRange(PaymentStatus.COMPLETED, startDate, endDate);
        Double refundedAmount = paymentRepository.sumAmountByStatusAndDateRange(PaymentStatus.REFUNDED, startDate, endDate);
        Long refundCount = paymentRepository.countByStatusAndDateRange(PaymentStatus.REFUNDED, startDate, endDate);
        totalRevenue = (totalRevenue == null) ? 0.0 : totalRevenue;
        totalTransactions = (totalTransactions == null) ? 0L : totalTransactions;
        refundedAmount = (refundedAmount == null) ? 0.0 : refundedAmount;
        refundCount = (refundCount == null) ? 0L : refundCount;
        Double averagePayment = totalTransactions == 0 ? 0.0 : totalRevenue / totalTransactions;
        return new RevenueReportDTO(totalRevenue, totalTransactions, averagePayment, refundedAmount, refundCount);
    }

    @Transactional
    public RefundResponseDTO refundSurgeAdjusted(Long paymentId, RefundRequestDTO requestDTO) {
        // b. Find payment
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));

        // c. Validate payment status is COMPLETED
        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only COMPLETED payments can be refunded. Current status: " + payment.getStatus());
        }

        // d. Build RefundRequest and select strategy (without throwing)
        com.team21.uber.payment.strategy.RefundRequest strategyRequest =
                new com.team21.uber.payment.strategy.RefundRequest(
                        requestDTO.getReason(), requestDTO.isRefundSurge());

        com.team21.uber.payment.strategy.RefundStrategySelector selector =
                new com.team21.uber.payment.strategy.RefundStrategySelector();

        com.team21.uber.payment.strategy.RefundStrategy strategy =
                selector.select(payment, strategyRequest);

        String strategyName = strategy.getClass().getSimpleName();

        // e. If NoRefundStrategy: log + invalidate + throw 400
        if (strategy instanceof com.team21.uber.payment.strategy.NoRefundStrategy) {
            // e(i) Log REFUND_DENIED to MongoDB
            Map<String, Object> deniedPayload = new HashMap<>();
            deniedPayload.put("paymentId", payment.getId());
            deniedPayload.put("method", payment.getMethod() != null ? payment.getMethod().name() : null);
            deniedPayload.put("amount", payment.getAmount());
            deniedPayload.put("strategyName", strategyName);
            deniedPayload.put("refundReason", requestDTO.getReason());
            deniedPayload.put("refundSurge", requestDTO.isRefundSurge());
            deniedPayload.put("denialReason", "refund window expired");
            eventPublisher.notifyObservers("REFUND_DENIED", deniedPayload);

            // e(ii) Invalidate S5-F10 and S5-F11 analytics caches
            cacheInvalidator.evictPattern("payment-service::S5-F10::*");
            cacheInvalidator.evictPattern("payment-service::S5-F11::*");

            // e(iii) Throw 400
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    com.team21.uber.payment.strategy.NoRefundStrategy.REASON_MESSAGE);
        }

        // f. Calculate refund amount via strategy
        com.team21.uber.payment.strategy.RefundResult result =
                strategy.calculateRefund(payment, strategyRequest);

        double refundAmount = result.getAmount();

        // f. Update payment status
        payment.setStatus(PaymentStatus.REFUNDED);

        // g. Update transactionDetails JSONB
        Map<String, Object> details = payment.getTransactionDetails();
        if (details == null) {
            details = new HashMap<>();
        }
        details.put("refundAmount", refundAmount);
        details.put("refundSurgeIncluded", requestDTO.isRefundSurge());
        details.put("refundReason", requestDTO.getReason());
        details.put("refundedAt", LocalDateTime.now().toString());
        payment.setTransactionDetails(details);

        // h. Save
        Payment saved = paymentRepository.save(payment);

        // h. Log REFUNDED event to MongoDB
        Map<String, Object> refundedPayload = new HashMap<>();
        refundedPayload.put("paymentId", saved.getId());
        refundedPayload.put("method", saved.getMethod() != null ? saved.getMethod().name() : null);
        refundedPayload.put("amount", saved.getAmount());
        refundedPayload.put("strategyName", strategyName);
        refundedPayload.put("refundReason", requestDTO.getReason());
        refundedPayload.put("refundAmount", refundAmount);
        refundedPayload.put("refundSurgeIncluded", requestDTO.isRefundSurge());
        eventPublisher.notifyObservers("REFUNDED", refundedPayload);

        // i. Invalidate caches
        invalidatePaymentCaches(paymentId);
        cacheInvalidator.evictPattern("payment-service::S5-F10::*");
        cacheInvalidator.evictPattern("payment-service::S5-F11::*");

        // j. Build response DTO
        RefundResponseDTO response = new RefundResponseDTO();
        response.setPaymentId(saved.getId());
        response.setRideId(saved.getRideId());
        response.setUserId(saved.getUserId());
        response.setOriginalAmount(saved.getAmount());
        response.setRefundAmount(refundAmount);
        response.setMethod(saved.getMethod());
        response.setStatus(saved.getStatus());
        response.setStrategyUsed(strategyName);
        response.setSurgeFeeIncluded(requestDTO.isRefundSurge());
        response.setTransactionDetails(saved.getTransactionDetails());
        response.setRefundedAt(LocalDateTime.now());

        return response;
    }

    @Transactional
    public Payment retryPayment(Long id) {
        Payment payment = getPaymentById(id);
        if (payment.getStatus() != PaymentStatus.FAILED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only failed payments can be retried. Current status: " + payment.getStatus());
        }
        payment.setStatus(PaymentStatus.COMPLETED);
        Map<String, Object> transactionDetails = payment.getTransactionDetails();
        if (transactionDetails == null) {
            transactionDetails = new HashMap<>();
        }
        Object retryAttemptObj = transactionDetails.get("retryAttempt");
        int currentRetryAttempt = 0;
        if (retryAttemptObj instanceof Number) {
            currentRetryAttempt = ((Number) retryAttemptObj).intValue();
        }
        transactionDetails.put("retryAttempt", currentRetryAttempt + 1);
        transactionDetails.put("gatewayResponse", "approved");
        payment.setTransactionDetails(transactionDetails);
        Payment saved = paymentRepository.save(payment);
        Map<String, Object> payload = new HashMap<>();
        payload.put("paymentId", saved.getId());
        payload.put("method", saved.getMethod() != null ? saved.getMethod().name() : null);
        payload.put("amount", saved.getAmount());
        payload.put("retryAttempt", currentRetryAttempt + 1);
        eventPublisher.notifyObservers("RETRY_ATTEMPTED", payload);
        invalidatePaymentCaches(id);
        return saved;
    }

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
            totalDiscount = paymentCoupons.stream()
                    .mapToDouble(PaymentCoupon::getDiscountApplied)
                    .sum();
        }
        double finalAmount = payment.getAmount() - totalDiscount;
        return new PaymentDetailsDTO(
                payment.getId(),
                payment.getRideId(),
                payment.getUserId(),
                payment.getAmount(),
                payment.getMethod(),
                payment.getStatus(),
                payment.getTransactionDetails(),
                appliedCoupons,
                totalDiscount,
                finalAmount);
    }

    @Transactional
    public PaymentDetailsDTO processPaymentForRide(Long rideId, PaymentRequestDTO request) {
        String rideStatus = paymentRepository.findRideStatusById(rideId);
        if (rideStatus == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ride not found with id: " + rideId);
        }
        if (!rideStatus.equals("COMPLETED")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ride is not completed. Current status: " + rideStatus);
        }
        if (paymentRepository.existsByRideIdAndStatus(rideId, PaymentStatus.COMPLETED)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "already paid");
        }
        Payment payment = paymentRepository.findByRideIdNative(rideId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Payment record not found for ride: " + rideId));
        Map<String, Object> details = new HashMap<>();
        details.put("method", request.getMethod());
        details.put("gatewayResponse", "APPROVED");
        details.put("receiptUrl", "https://receipt.example.com/" + payment.getId());
        if (request.getCardLastFour() != null) {
            details.put("cardLastFour", request.getCardLastFour());
        }
        double surgeFee;
        try {
            String metadataJson = paymentRepository.findRideMetadataById(rideId);
            if (metadataJson != null) {
                Map<String, Object> metadata = new com.fasterxml.jackson.databind.ObjectMapper()
                        .readValue(metadataJson, new com.fasterxml.jackson.core.type.TypeReference<>() {});
                Object multiplierObj = metadata.get("surgeMultiplier");
                if (multiplierObj != null) {
                    double surgeMultiplier = Double.parseDouble(multiplierObj.toString());
                    double baseFare = payment.getAmount() / surgeMultiplier;
                    surgeFee = baseFare * (surgeMultiplier - 1);
                } else {
                    surgeFee = payment.getAmount() * 0.15;
                }
            } else {
                surgeFee = payment.getAmount() * 0.15;
            }
        } catch (Exception e) {
            surgeFee = payment.getAmount() * 0.15;
        }
        details.put("surgeFee", surgeFee);
        String transactionDetailsJson;
        try {
            transactionDetailsJson = new com.fasterxml.jackson.databind.ObjectMapper()
                    .writeValueAsString(details);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to serialize transaction details");
        }
        int updated = paymentRepository.processPaymentNative(rideId, request.getMethod(), transactionDetailsJson);
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Payment update failed");
        }
        Payment saved = paymentRepository.findById(payment.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        Map<String, Object> payload = new HashMap<>();
        payload.put("paymentId", saved.getId());
        payload.put("method", saved.getMethod() != null ? saved.getMethod().name() : null);
        payload.put("amount", saved.getAmount());
        eventPublisher.notifyObservers("COMPLETED", payload);
        invalidatePaymentCaches(saved.getId());
        return new PaymentDetailsDTO(
                saved.getId(),
                saved.getRideId(),
                saved.getUserId(),
                saved.getAmount(),
                saved.getMethod(),
                saved.getStatus(),
                saved.getTransactionDetails(),
                new ArrayList<>(),
                0.0,
                saved.getAmount());
    }

    private PaymentDetailsDTO toDTO(Payment payment) {
        double totalDiscount = payment.getPaymentCoupons()
                .stream()
                .mapToDouble(PaymentCoupon::getDiscountApplied)
                .sum();
        double finalAmount = payment.getAmount() - totalDiscount;
        List<AppliedCouponDTO> coupons = payment.getPaymentCoupons()
                .stream()
                .map(pc -> new AppliedCouponDTO(
                        pc.getCoupon().getCode(),
                        pc.getCoupon().getDiscountType(),
                        pc.getDiscountApplied(),
                        pc.getAppliedAt()))
                .toList();
        return new PaymentDetailsDTO(
                payment.getId(),
                payment.getRideId(),
                payment.getUserId(),
                payment.getAmount(),
                payment.getMethod(),
                payment.getStatus(),
                payment.getTransactionDetails(),
                coupons,
                totalDiscount,
                finalAmount);
    }

    private void invalidatePaymentCaches(Long id) {
        cacheInvalidator.evictPattern("payment-service::payment::" + id);
        cacheInvalidator.evictPattern("payment-service::S5-F1::*");
        cacheInvalidator.evictPattern("payment-service::S5-F3::*");
        cacheInvalidator.evictPattern("payment-service::S5-F6::*");
        cacheInvalidator.evictPattern("payment-service::S5-F8::" + id);
        cacheInvalidator.evictPattern("payment-service::S5-F9::*");
        cacheInvalidator.evictPattern("payment-service::S5-F10::*");
        cacheInvalidator.evictPattern("payment-service::S5-F11::*");
    }

    @RestControllerAdvice
    public class GlobalExceptionHandler {

        @ExceptionHandler(ResponseStatusException.class)
        public ResponseEntity<Map<String, String>> handleResponseStatusException(ResponseStatusException ex) {
            return ResponseEntity
                    .status(ex.getStatusCode())
                    .body(Map.of("message", ex.getReason()));
        }
    }

}
