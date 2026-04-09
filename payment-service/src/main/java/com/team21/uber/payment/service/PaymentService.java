package com.team21.uber.payment.service;

import com.team21.uber.payment.model.Payment;
import com.team21.uber.payment.model.PaymentStatus;
import com.team21.uber.payment.repository.CouponRepository;
import com.team21.uber.payment.repository.PaymentCouponRepository;
import com.team21.uber.payment.repository.PaymentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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

}
