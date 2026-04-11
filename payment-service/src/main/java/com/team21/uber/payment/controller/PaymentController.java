package com.team21.uber.payment.controller;

import com.team21.uber.payment.dto.PaymentRequestDTO;
import com.team21.uber.payment.dto.PaymentDetailsDTO;


import com.team21.uber.payment.dto.PaymentRequestDTO;
import com.team21.uber.payment.dto.RevenueReportDTO;
import com.team21.uber.payment.dto.PaymentDetailsDTO;
import com.team21.uber.payment.dto.UserPaymentSummaryDTO;
import com.team21.uber.payment.dto.*;
import com.team21.uber.payment.dto.PaymentDetailsDTO;
import com.team21.uber.payment.service.CouponService;
import com.team21.uber.payment.service.PaymentService;
import com.team21.uber.payment.model.Payment;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final CouponService couponService;

    public PaymentController(PaymentService paymentService, CouponService couponService) {
        this.paymentService = paymentService;
        this.couponService = couponService;
    }

    @PostMapping
    public ResponseEntity<Payment> create(@RequestBody Payment payment) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.createPayment(payment));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Payment> getById(@PathVariable Long id) {
        return ResponseEntity.ok(paymentService.getPaymentById(id));
    }

    @GetMapping
    public ResponseEntity<List<Payment>> getAll() {
        return ResponseEntity.ok(paymentService.getAllPayments());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Payment> update(@PathVariable Long id, @RequestBody Payment payment) {
        return ResponseEntity.ok(paymentService.updatePayment(id, payment));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        paymentService.deletePayment(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/ride/{rideId}")
    public ResponseEntity<PaymentDetailsDTO> processPayment(
            @PathVariable Long rideId,
            @RequestBody PaymentRequestDTO request) {
        PaymentDetailsDTO response = paymentService.processPaymentForRide(rideId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    @GetMapping("/{paymentId}/details")
    public ResponseEntity<PaymentDetailsDTO> getPaymentDetails(@PathVariable Long paymentId) {
        PaymentDetailsDTO details = paymentService.getPaymentDetails(paymentId);
        return ResponseEntity.ok(details);
    }
  
    @PutMapping("/{id}/retry")
    public ResponseEntity<Payment> retryPayment(@PathVariable Long id) {
        Payment updatedPayment = paymentService.retryPayment(id);
        return ResponseEntity.ok(updatedPayment);
    }

    // GET /api/payments/reports/revenue?startDate=...&endDate=...
    @GetMapping("/reports/revenue")
    public ResponseEntity<RevenueReportDTO> getRevenueReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        RevenueReportDTO report = paymentService.getRevenueReport(startDate, endDate);
        return ResponseEntity.ok(report);
    }

    @PostMapping("/{paymentId}/coupons/{couponId}")
    public ResponseEntity<PaymentDetailsDTO> applyCoupon(
            @PathVariable Long paymentId,
            @PathVariable Long couponId) {
        PaymentDetailsDTO response = paymentService.applyCoupon(paymentId, couponId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/user/{userId}/summary")
    public ResponseEntity<UserPaymentSummaryDTO> userSummary(@PathVariable Long userId){
        return ResponseEntity.ok(paymentService.getUserPaymentSummary(userId));
    }
  
    @PutMapping("/{id}/refund")
    public ResponseEntity<Payment> refund(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(paymentService.processRefund(id, body.get("reason")));
    }

    @PostMapping("/ride/{rideId}")
    public ResponseEntity<PaymentDetailsDTO> processPayment(
            @PathVariable Long rideId,
            @RequestBody PaymentRequestDTO request) {
        PaymentDetailsDTO response = paymentService.processPaymentForRide(rideId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    @GetMapping("/search")
    public ResponseEntity<List<Payment>> search (
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)LocalDate endDate){
        LocalDateTime start = (startDate != null) ? startDate.atStartOfDay() : LocalDateTime.MIN;
        LocalDateTime end = (endDate != null) ? endDate.atTime(23, 59, 59) : LocalDateTime.MAX;

        return ResponseEntity.ok(paymentService.searchPayments(status, start, end));
    }

    @GetMapping("/coupons/top-used")
    public ResponseEntity<List<CouponUsageDTO>> getTopUsedCoupons(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(couponService.getTopUsedCoupons(limit));
    }
}
