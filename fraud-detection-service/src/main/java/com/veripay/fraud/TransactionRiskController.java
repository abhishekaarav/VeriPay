package com.veripay.fraud;

import com.veripay.payments.ApiError;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class TransactionRiskController {
    record Assessment(UUID transactionId, RiskEngine.Decision decision, int score,
                      List<String> signals, FraudAudit.Verdict review) {}

    private final AuditRepository audits;

    TransactionRiskController(AuditRepository audits) {
        this.audits = audits;
    }

    @GetMapping("/api/internal/risk/{id}")
    Assessment assessment(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        var audit = audits.findByIdAndSenderId(id, UUID.fromString(token.getSubject()))
                .orElseThrow(ApiError::missing);
        var risk = audit.risk();
        return new Assessment(id, risk.decision(), risk.score(), risk.reasons(),
                audit.review() == null ? null : audit.review().verdict());
    }
}
