package com.team21.uber.payment.dto;

import java.util.Map;

public class UserPaymentSummaryDTO {

    private Long userId;
    private Integer totalPayments;
    private Double totalAmount;
    private Map<String, Double> methodBreakdown;

    public UserPaymentSummaryDTO(Long userId, Integer totalPayments, Double totalAmount, Map<String, Double> methodBreakdown) {
        this.userId = userId;
        this.totalPayments = totalPayments;
        this.totalAmount = totalAmount;
        this.methodBreakdown = methodBreakdown;
    }

    public Long getUserId() { return userId; }
    public Integer getTotalPayments() { return totalPayments; }
    public Double getTotalAmount() { return totalAmount; }
    public Map<String, Double> getMethodBreakdown() { return methodBreakdown; }
}
