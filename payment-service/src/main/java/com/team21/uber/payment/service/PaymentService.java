package com.team21.uber.payment.service;

import com.team21.uber.payment.dto.PaymentDetailsDTO;
import com.team21.uber.payment.dto.PaymentRequestDTO;
import com.team21.uber.payment.model.*;
import com.team21.uber.payment.repository.CouponRepository;
import com.team21.uber.payment.repository.PaymentCouponRepository;
import com.team21.uber.payment.repository.PaymentRepository;


import com.team21.uber.payment.repository.RideRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
    private final RideRepository rideRepository;

    public PaymentService(PaymentRepository paymentRepository,
                          CouponRepository couponRepository,
                          PaymentCouponRepository paymentCouponRepository,RideRepository rideRepository ) {
        this.paymentRepository = paymentRepository;
        this.couponRepository = couponRepository;
        this.paymentCouponRepository = paymentCouponRepository;
        this.rideRepository=rideRepository;
    }

    public Payment createPayment(Payment payment) {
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
        existing.setAmount(updated.getAmount());
        existing.setMethod(updated.getMethod());
        existing.setStatus(updated.getStatus());
        existing.setTransactionDetails(updated.getTransactionDetails());
        return paymentRepository.save(existing);
    }

    public void deletePayment(Long id) {
        getPaymentById(id);
        paymentRepository.deleteById(id);
    }
    @Transactional
    public PaymentDetailsDTO processPaymentForRide(Long rideId, PaymentRequestDTO request) {

        // 1. Find ride via shared DB
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ride not found with id: " + rideId));

        // 2. Must be COMPLETED
        if (ride.getStatus() != RideStatus.COMPLETED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ride is not completed. Current status: " + ride.getStatus());
        }

        // 3. Find payment for ride
        Payment payment = paymentRepository.findByRideId(rideId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Payment not found for ride: " + rideId));

        // 4. Already paid check
        if (payment.getStatus() == PaymentStatus.COMPLETED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "already paid");
        }

        // 5. Set payment data
        payment.setMethod(PaymentMethod.valueOf(request.getMethod()));
        payment.setStatus(PaymentStatus.COMPLETED);

        Map<String, Object> details = new HashMap<>();
        details.put("gatewayResponse", "SUCCESS");
        details.put("receiptUrl", "https://receipt.example.com/" + payment.getId());
        details.put("method", request.getMethod());
        details.put("processedAt", LocalDateTime.now().toString());

        if (request.getCardLastFour() != null) {
            details.put("cardLastFour", request.getCardLastFour());
        }

        payment.setTransactionDetails(details);

        // 6. Save
        Payment saved = paymentRepository.save(payment);

        // 7. Return DTO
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

}
