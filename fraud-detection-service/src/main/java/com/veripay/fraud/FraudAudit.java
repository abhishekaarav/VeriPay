package com.veripay.fraud;

import com.veripay.payments.Event;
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
record FraudAudit(@Id UUID id, UUID senderId, UUID recipientId, BigDecimal amount, String device, String location,
                  Instant occurredAt, Instant assessedAt, long count, BigDecimal total, RiskEngine.Risk risk,
                  Review review, Event queued, @Version Long version) {
    enum Verdict { CONFIRMED_FRAUD, FALSE_POSITIVE }

    record Review(UUID admin, Verdict verdict, String reason, Instant reviewedAt) {}

    FraudAudit reviewed(Review review, Event decision) {
        return new FraudAudit(id, senderId, recipientId, amount, device, location, occurredAt, assessedAt,
                count, total, risk, review, decision, version);
    }
}
