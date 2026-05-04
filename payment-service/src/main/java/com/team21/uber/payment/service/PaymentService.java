package com.team21.uber.payment.service;

import com.team21.uber.payment.dto.*;
import com.team21.uber.payment.model.Payment;
import com.team21.uber.payment.model.PaymentCoupon;
import com.team21.uber.payment.dto.AppliedCouponDTO;
import com.team21.uber.payment.dto.PaymentDetailsDTO;
import com.team21.uber.payment.model.*;
import com.team21.uber.payment.model.PaymentStatus;
import com.team21.uber.payment.repository.CouponRepository;
import com.team21.uber.payment.repository.PaymentCouponRepository;
import com.team21.uber.payment.repository.PaymentRepository;


//import jakarta.transaction.Transactional;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final CouponRepository couponRepository;
    private final PaymentCouponRepository paymentCouponRepository;

    public PaymentService(PaymentRepository paymentRepository,
                          CouponRepository couponRepository,
                          PaymentCouponRepository paymentCouponRepository) {
        this.paymentRepository = paymentRepository;
        this.couponRepository = couponRepository;
        this.paymentCouponRepository = paymentCouponRepository;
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
        return paymentRepository.save(payment);
    }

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

        return paymentRepository.save(existing);
    }

    public void deletePayment(Long id) {
        getPaymentById(id);
        paymentRepository.deleteById(id);
    }
  
    public RevenueReportDTO getRevenueReport(LocalDateTime startDate, LocalDateTime endDate) {

        // 1. Validate date range
        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "startDate must not be after endDate"
            );
        }

        // 2. Convert LocalDate → LocalDateTime (full-day range)
//        LocalDateTime start = startDate.atStartOfDay();
//        LocalDateTime end = endDate.atTime(LocalTime.MAX);

        // 3. Completed payments
        Double totalRevenue = paymentRepository.sumAmountByStatusAndDateRange(
                PaymentStatus.COMPLETED, startDate, endDate);

        Long totalTransactions = paymentRepository.countByStatusAndDateRange(
                PaymentStatus.COMPLETED, startDate, endDate);

        // 4. Refunded payments
        Double refundedAmount = paymentRepository.sumAmountByStatusAndDateRange(
                PaymentStatus.REFUNDED, startDate, endDate);

        Long refundCount = paymentRepository.countByStatusAndDateRange(
                PaymentStatus.REFUNDED, startDate, endDate);

        // 5. Null safety (important because SUM can return null)
        totalRevenue = (totalRevenue == null) ? 0.0 : totalRevenue;
        totalTransactions = (totalTransactions == null) ? 0L : totalTransactions;
        refundedAmount = (refundedAmount == null) ? 0.0 : refundedAmount;
        refundCount = (refundCount == null) ? 0L : refundCount;

        // 6. Derived metric
        Double averagePayment =
                totalTransactions == 0 ? 0.0 : totalRevenue / totalTransactions;

        // 7. Build response
        return new RevenueReportDTO(
                totalRevenue,
                totalTransactions,
                averagePayment,
                refundedAmount,
                refundCount
        );
    }


    @Transactional
    public PaymentDetailsDTO applyCoupon(Long paymentId, Long couponId) {

        // a. Find payment
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new  ResponseStatusException(HttpStatus.NOT_FOUND,"Payment not found with id: " + paymentId));

        // b. Payment must be PENDING
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot apply coupon to a completed/cancelled payment");
        }

        // c. Find coupon
        Coupon coupon = couponRepository.findById(couponId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Coupon not found with id: " + couponId));

        // d. Validate coupon usability
        if (!coupon.getActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Coupon is not active");
        }
        if (coupon.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Coupon has expired");
        }
        if (coupon.getCurrentUses() >= coupon.getMaxUses()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Coupon usage limit reached");
        }

        // e. Check duplicate
        if (paymentCouponRepository.existsByPaymentIdAndCouponId(paymentId, couponId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Coupon already applied");
        }

        // f. Calculate discount
        double discount;
        if (coupon.getDiscountType() == DiscountType.PERCENTAGE) {
            discount = payment.getAmount() * coupon.getDiscountValue() / 100.0;
        } else {
            discount = coupon.getDiscountValue();
        }
        // Cap discount at payment amount
        if (discount > payment.getAmount()) {
            discount = payment.getAmount();
        }

        // g. Create join entity
        PaymentCoupon paymentCoupon = new PaymentCoupon();
        paymentCoupon.setPayment(payment);
        paymentCoupon.setCoupon(coupon);
        paymentCoupon.setDiscountApplied(discount);
        paymentCoupon.setAppliedAt(LocalDateTime.now());

        // h. Increment coupon uses
        coupon.setCurrentUses(coupon.getCurrentUses() + 1);

        // i. Save both
        paymentCouponRepository.save(paymentCoupon);
        couponRepository.save(coupon);

        // j. Re-fetch payment to get fresh coupon list and return
        Payment updated = paymentRepository.findById(paymentId).get();
        return toDTO(updated);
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
                        pc.getAppliedAt()
                ))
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
                finalAmount
        );
    }



    public UserPaymentSummaryDTO getUserPaymentSummary(Long userId){

        if (paymentRepository.countUsersById(userId) ==0){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }

        List<Object[]> rows = paymentRepository.getCompletedPaymentsByMethod(userId);
        Map<String, Double> methodBreakdown = new LinkedHashMap<>();
        int totalPayment = 0;
        double totalAmount = 0.0;

        for (Object[] row : rows){
            String method = (String) row[0];
            long count = ((Number) row[1]).longValue();
            double sum = ((Number)row[2]).doubleValue();
            methodBreakdown.put(method, sum);
            totalPayment += count;
            totalAmount += sum;
        }

        return new UserPaymentSummaryDTO(userId, totalPayment, totalAmount, methodBreakdown);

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

        return paymentRepository.save(payment);
    }

    public List<Payment> searchPayments(String status, LocalDateTime start, LocalDateTime end){
        return paymentRepository.searchByStatusAndDateRange(status, start, end);
    }

    @Transactional
    public RefundResponseDTO refundSurgeAdjusted(Long paymentId, RefundRequestDTO requestDTO) {
        // a. Find payment
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));

        // b. Validate payment status is COMPLETED
        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only COMPLETED payments can be refunded. Current status: " + payment.getStatus());
        }

        // c. Build RefundRequest and select strategy
        com.team21.uber.payment.strategy.RefundRequest strategyRequest =
                new com.team21.uber.payment.strategy.RefundRequest(
                        requestDTO.getReason(), requestDTO.isRefundSurge());

        com.team21.uber.payment.strategy.RefundStrategySelector selector =
                new com.team21.uber.payment.strategy.RefundStrategySelector();

        com.team21.uber.payment.strategy.RefundStrategy strategy =
                selector.select(payment, strategyRequest);

        // d. Log REFUND_DENIED if NoRefundStrategy and return 400
        if (strategy instanceof com.team21.uber.payment.strategy.NoRefundStrategy) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    com.team21.uber.payment.strategy.NoRefundStrategy.REASON_MESSAGE);
        }

        // e. Calculate refund amount via strategy
        com.team21.uber.payment.strategy.RefundResult result =
                strategy.calculateRefund(payment, strategyRequest);

        // f. Update payment status
        payment.setStatus(PaymentStatus.REFUNDED);

        // g. Update transactionDetails JSONB
        Map<String, Object> details = payment.getTransactionDetails();
        if (details == null) {
            details = new HashMap<>();
        }
        details.put("refundAmount", result.getAmount());
        details.put("refundSurgeIncluded", requestDTO.isRefundSurge());
        details.put("refundReason", requestDTO.getReason());
        details.put("refundedAt", LocalDateTime.now().toString());
        payment.setTransactionDetails(details);

        // h. Save
        Payment saved = paymentRepository.save(payment);

        // i. Build response DTO
        RefundResponseDTO response = new RefundResponseDTO();
        response.setPaymentId(saved.getId());
        response.setRideId(saved.getRideId());
        response.setUserId(saved.getUserId());
        response.setOriginalAmount(saved.getAmount());
        response.setRefundAmount(result.getAmount());
        response.setMethod(saved.getMethod());
        response.setStatus(saved.getStatus());
        response.setStrategyUsed(strategy.getClass().getSimpleName());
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

        return paymentRepository.save(payment);
    }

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
                            pc.getAppliedAt()
                    ))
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
                finalAmount
        );
    }

    //S5-F4
    @Transactional
    public PaymentDetailsDTO processPaymentForRide(Long rideId, PaymentRequestDTO request) {
        // 1. Verify ride exists — 404 if not found
        String rideStatus = paymentRepository.findRideStatusById(rideId);
        if (rideStatus == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ride not found with id: " + rideId);
        }

        // 2. Ride must be COMPLETED — 400 if different status
        if (!rideStatus.equals("COMPLETED")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ride is not completed. Current status: " + rideStatus);
        }

        // 3. Check no COMPLETED payment exists — 400 "already paid"
        if (paymentRepository.existsByRideIdAndStatus(rideId, PaymentStatus.COMPLETED)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "already paid");
        }

        // 4. Get the PENDING payment row created upon ride completion
        Payment payment = paymentRepository.findByRideIdNative(rideId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Payment record not found for ride: " + rideId));

        // 5. Build JSONB transaction details
        Map<String, Object> details = new HashMap<>();
        details.put("method", request.getMethod());
        details.put("gatewayResponse", "APPROVED");
        details.put("receiptUrl", "https://receipt.example.com/" + payment.getId());
        if (request.getCardLastFour() != null) {
            details.put("cardLastFour", request.getCardLastFour());
        }
        // ── M2 addition: compute and store surgeFee ──────────────────────────
        double surgeFee=2.0;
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

        // 6. Convert to JSON string
        String transactionDetailsJson;
        try {
            transactionDetailsJson = new com.fasterxml.jackson.databind.ObjectMapper()
                    .writeValueAsString(details);
        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Failed to serialize transaction details");
        }

        // 7. Execute native UPDATE
        int updated = paymentRepository.processPaymentNative(
                rideId,
                request.getMethod(),
                transactionDetailsJson
        );

        if (updated == 0) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Payment update failed");
        }

// 8. Fetch fresh from DB by ID (not by rideId to avoid cache)
        Payment saved = paymentRepository.findById(payment.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Payment not found"));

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
                saved.getAmount()
        );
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
