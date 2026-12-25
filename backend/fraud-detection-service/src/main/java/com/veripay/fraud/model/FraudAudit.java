package com.veripay.fraud.model;

import com.veripay.payments.model.Event;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("fraud_audits")
@CompoundIndex(name = "sender_history", def = "{'senderId':1,'count':-1}")
@CompoundIndex(name = "review_queue", def = "{'risk.decision':1,'occurredAt':-1}")
public record FraudAudit(@Id UUID id, UUID senderId, UUID recipientId, BigDecimal amount, String device, String location,
                  Instant occurredAt, Instant assessedAt, long count, BigDecimal total, Risk risk,
                  Review review, Event queued, @Version Long version) {
    public enum Verdict { CONFIRMED_FRAUD, FALSE_POSITIVE }

    public record Review(UUID admin, Verdict verdict, String reason, Instant reviewedAt) {}

    public FraudAudit reviewed(Review review, Event decision) {
        return new FraudAudit(id, senderId, recipientId, amount, device, location, occurredAt, assessedAt,
                count, total, risk, review, decision, version);
    }
}
