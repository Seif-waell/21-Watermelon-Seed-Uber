package com.team21.uber.payment.service;

import com.team21.uber.payment.dto.RevenueReportDTO;
import com.team21.uber.payment.model.Payment;
import com.team21.uber.payment.model.PaymentStatus;
import com.team21.uber.payment.repository.CouponRepository;
import com.team21.uber.payment.repository.PaymentCouponRepository;
import com.team21.uber.payment.repository.PaymentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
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

    public RevenueReportDTO getRevenueReport(LocalDate startDate, LocalDate endDate) {

        // 1. Validate date range
        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "startDate must not be after endDate"
            );
        }

        // 2. Convert LocalDate → LocalDateTime (full-day range)
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(LocalTime.MAX);

        // 3. Completed payments
        Double totalRevenue = paymentRepository.sumAmountByStatusAndDateRange(
                PaymentStatus.COMPLETED, start, end);

        Long totalTransactions = paymentRepository.countByStatusAndDateRange(
                PaymentStatus.COMPLETED, start, end);

        // 4. Refunded payments
        Double refundedAmount = paymentRepository.sumAmountByStatusAndDateRange(
                PaymentStatus.REFUNDED, start, end);

        Long refundCount = paymentRepository.countByStatusAndDateRange(
                PaymentStatus.REFUNDED, start, end);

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
}
