package com.team21.uber.payment.service;

import com.team21.uber.payment.dto.AppliedCouponDTO;
import com.team21.uber.payment.dto.PaymentDetailsDTO;
import com.team21.uber.payment.model.*;
import com.team21.uber.payment.repository.CouponRepository;
import com.team21.uber.payment.repository.PaymentCouponRepository;
import com.team21.uber.payment.repository.PaymentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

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


    }


