package com.veripay.fraud.dto;

import com.veripay.fraud.model.FraudAudit;
import com.veripay.fraud.model.Risk;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class FraudDto {
    private FraudDto() {}

    public record ReviewRequest(@NotNull FraudAudit.Verdict verdict, @NotBlank @Size(max = 500) String reason) {}

    public record Case(UUID transactionId, UUID senderId, UUID recipientId, BigDecimal amount,
                Instant occurredAt, Risk risk, FraudAudit.Review review) {
        public static Case from(FraudAudit audit) {
            return new Case(audit.id(), audit.senderId(), audit.recipientId(), audit.amount(),
                    audit.occurredAt(), audit.risk(), audit.review());
        }
    }
}
