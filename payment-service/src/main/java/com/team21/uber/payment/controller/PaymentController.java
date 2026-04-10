package com.team21.uber.payment.controller;

import com.team21.uber.payment.dto.PaymentDetailsDTO;
import com.team21.uber.payment.dto.PaymentRequestDTO;
import com.team21.uber.payment.service.PaymentService;
import com.team21.uber.payment.model.Payment;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// ✅🍉❌‼️🆘⚠️
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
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

    /// 🍉
//    @PostMapping("/ride/{rideId}")
//    public ResponseEntity<PaymentDetailsDTO> processPayment(
//            @PathVariable Long rideId,
//            @RequestBody PaymentRequestDTO request) {
//        PaymentDetailsDTO response = paymentService.processPaymentForRide(rideId, request);
//        return ResponseEntity.status(HttpStatus.CREATED).body(response);
//    }
}
