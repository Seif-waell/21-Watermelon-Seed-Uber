package com.team21.uber.payment.events;

import org.springframework.data.mongodb.repository.MongoRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface PaymentAuditEventRepository extends MongoRepository<PaymentAuditEvent, String> {

    List<PaymentAuditEvent> findByPaymentIdOrderByTimestampDesc(Long paymentId);

    List<PaymentAuditEvent> findByActionAndTimestampBetween(
            String action, LocalDateTime start, LocalDateTime end);
}