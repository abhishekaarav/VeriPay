package com.veripay.fraud;

import com.veripay.payments.Event;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RiskEngineTest {
    private final RiskEngine engine = new RiskEngine();
    private final Instant now = Instant.parse("2026-01-01T12:00:00Z");
    private final UUID user = UUID.randomUUID();
    private final UUID receiver = UUID.randomUUID();

    private Event payment(String amount, String device, String city) {
        return new Event(UUID.randomUUID(), Event.Kind.PAYMENT_PENDING, UUID.randomUUID(), user, receiver,
                new BigDecimal(amount), device, city, now);
    }

    private FraudAudit history(long age) {
        return new FraudAudit(UUID.randomUUID(), user, receiver, BigDecimal.valueOf(100), "phone", "Delhi",
                now.minusSeconds(age), now, 2, BigDecimal.valueOf(200),
                new RiskEngine.Risk(0, RiskEngine.Decision.ALLOWED, BigDecimal.ZERO, 1, List.of()), null, null, 0L);
    }

    @Test
    void normalFirstPaymentIsAllowed() {
        var result = engine.score(payment("100", "phone", "Delhi"), 1, null);
        assertThat(result.score()).isZero();
        assertThat(result.decision()).isEqualTo(RiskEngine.Decision.ALLOWED);
    }

    @Test
    void comparesAgainstPriorAverage() {
        var result = engine.score(payment("500", "phone", "Delhi"), 1, history(60));
        assertThat(result.average()).isEqualByComparingTo("100");
        assertThat(result.decision()).isEqualTo(RiskEngine.Decision.FLAGGED);
        assertThat(result.reasons()).containsExactly("AMOUNT_ANOMALY");
    }

    @Test
    void changedDeviceAndRapidJumpTriggerReviewButOldLocationDoesNot() {
        var event = payment("100", "laptop", "Pune");
        assertThat(engine.score(event, 1, history(300)).decision()).isEqualTo(RiskEngine.Decision.FLAGGED);
        assertThat(engine.score(event, 1, history(7200)).reasons()).containsExactly("NEW_DEVICE");
    }

    @Test
    void burstBlocksAndCombinedSignalsAreCapped() {
        assertThat(engine.score(payment("1", "phone", "Delhi"), 8, null).decision())
                .isEqualTo(RiskEngine.Decision.BLOCKED);
        var risk = engine.score(payment("2000", "other", "Mumbai"), 8, history(10));
        assertThat(risk.score()).isEqualTo(100);
        assertThat(risk.reasons()).hasSize(4);
    }
}
