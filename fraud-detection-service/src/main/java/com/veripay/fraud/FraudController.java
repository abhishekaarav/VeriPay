package com.veripay.fraud;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/fraud")
class FraudController {
    record ReviewRequest(@NotNull FraudAudit.Verdict verdict, @NotBlank @Size(max = 500) String reason) {}

    record Case(UUID transactionId, UUID senderId, UUID recipientId, BigDecimal amount,
                Instant occurredAt, RiskEngine.Risk risk, FraudAudit.Review review) {
        static Case from(FraudAudit audit) {
            return new Case(audit.id(), audit.senderId(), audit.recipientId(), audit.amount(),
                    audit.occurredAt(), audit.risk(), audit.review());
        }
    }

    private final FraudService service;

    FraudController(FraudService service) {
        this.service = service;
    }

    @GetMapping
    List<Case> highRisk(@RequestParam(defaultValue = "0") @Min(0) int page,
                        @RequestParam(defaultValue = "25") @Min(1) @Max(100) int size) {
        return service.highRisk(page, size).stream().map(Case::from).toList();
    }

    @PostMapping("/{id}/review")
    Case review(@AuthenticationPrincipal Jwt token, @PathVariable UUID id,
                @Valid @RequestBody ReviewRequest request) {
        return Case.from(service.review(id, UUID.fromString(token.getSubject()), request.verdict(), request.reason()));
    }
}
