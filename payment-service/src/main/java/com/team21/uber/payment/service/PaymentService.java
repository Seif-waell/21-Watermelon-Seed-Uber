package com.team21.uber.payment.service;

import com.team21.uber.payment.dto.UserPaymentSummaryDTO;
import com.team21.uber.payment.model.Payment;
import com.team21.uber.payment.model.PaymentStatus;
import com.team21.uber.payment.repository.CouponRepository;
import com.team21.uber.payment.repository.PaymentCouponRepository;
import com.team21.uber.payment.repository.PaymentRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.time.LocalDateTime;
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

}
