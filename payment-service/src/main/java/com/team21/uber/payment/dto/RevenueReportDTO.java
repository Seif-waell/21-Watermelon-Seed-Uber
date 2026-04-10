package com.team21.uber.payment.dto;

public class RevenueReportDTO {
    private Double totalRevenue;
    private Long totalTransactions;
    private Double averagePayment;
    private Double refundedAmount;
    private Long refundCount;

    public RevenueReportDTO(Double totalRevenue, Long totalTransactions, Double averagePayment, Double refundedAmount, Long refundCount) {
        this.totalRevenue = totalRevenue;
        this.totalTransactions = totalTransactions;
        this.averagePayment = averagePayment;
        this.refundedAmount = refundedAmount;
        this.refundCount = refundCount;
    }

    public Double getTotalRevenue() { return totalRevenue; }
    public Long getTotalTransactions() { return totalTransactions; }
    public Double getAveragePayment() { return averagePayment; }
    public Double getRefundedAmount() { return refundedAmount; }
    public Long getRefundCount() { return refundCount; }
}
