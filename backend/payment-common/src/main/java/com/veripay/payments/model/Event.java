package com.veripay.payments.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Event(UUID id, Kind kind, UUID referenceId, UUID senderId, UUID recipientId,
                    BigDecimal amount, String device, String location, Instant occurredAt) {
    public enum Kind {
        PAYMENT_PENDING, PAYMENT_SUCCEEDED, PAYMENT_FAILED, PAYMENT_REFUNDED,
        SPLIT_CREATED, COLLECT_REQUESTED, COLLECT_DECLINED, AUTOPAY_REMINDER,
        DISPUTE_OPENED, DISPUTE_APPROVED, DISPUTE_REJECTED,
        FRAUD_ALLOWED, FRAUD_FLAGGED, FRAUD_BLOCKED, FRAUD_CLEARED, FRAUD_CONFIRMED
    }

    public Event {
        Objects.requireNonNull(id);
        Objects.requireNonNull(kind);
        Objects.requireNonNull(referenceId);
        Objects.requireNonNull(senderId);
        Objects.requireNonNull(recipientId);
        Objects.requireNonNull(occurredAt);
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2) {
            throw new IllegalArgumentException("Invalid event amount");
        }
    }

    public Event next(Kind nextKind) {
        return new Event(UUID.randomUUID(), nextKind, referenceId, senderId, recipientId, amount,
                null, null, Instant.now());
    }

    public boolean fraud() {
        return kind.name().startsWith("FRAUD_");
    }
}
