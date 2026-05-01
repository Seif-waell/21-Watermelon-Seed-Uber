package com.team21.uber.payment.events;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Document(collection = "payment_audit_trail")
public class PaymentAuditEvent implements MongoEvent {

    @Id
    private String id;
    private Long paymentId;
    private String method;
    private Double amount;
    private String action;
    private LocalDateTime timestamp;
    private Map<String, Object> details = new HashMap<>();

    public PaymentAuditEvent() {}

    public PaymentAuditEvent(Long paymentId,
                             String method,
                             Double amount,
                             String action,
                             Map<String, Object> details) {
        this.paymentId = paymentId;
        this.method = method;
        this.amount = amount;
        this.action = action;
        this.details = details == null ? new HashMap<>() : details;
        this.timestamp = LocalDateTime.now();
    }

    @Override public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Long getPaymentId() { return paymentId; }
    public void setPaymentId(Long paymentId) { this.paymentId = paymentId; }
    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }
    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }
    @Override public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    @Override public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    @Override public Map<String, Object> getDetails() { return details; }
    public void setDetails(Map<String, Object> details) { this.details = details; }
}