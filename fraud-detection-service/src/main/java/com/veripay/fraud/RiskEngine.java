package com.veripay.fraud;

import com.veripay.payments.Event;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class RiskEngine {
    enum Decision { ALLOWED, FLAGGED, BLOCKED }

    record Risk(int score, Decision decision, BigDecimal average, int velocity, List<String> reasons) {}

    Risk score(Event payment, int velocity, FraudAudit previous) {
        int score = 0;
        BigDecimal average = BigDecimal.ZERO;
        var reasons = new ArrayList<String>();
        if (velocity >= 4) {
            score += velocity >= 8 ? 80 : 25;
            reasons.add("VELOCITY");
        }
        if (previous != null) {
            average = previous.total().divide(BigDecimal.valueOf(previous.count()), 2, RoundingMode.HALF_UP);
            if (payment.amount().compareTo(BigDecimal.valueOf(500)) >= 0
                    && payment.amount().compareTo(average.multiply(BigDecimal.valueOf(4))) >= 0) {
                score += payment.amount().compareTo(average.multiply(BigDecimal.TEN)) >= 0 ? 60 : 40;
                reasons.add("AMOUNT_ANOMALY");
            }
            if (!previous.device().equals(payment.device())) {
                score += 25;
                reasons.add("NEW_DEVICE");
            }
            Duration interval = Duration.between(previous.occurredAt(), payment.occurredAt()).abs();
            if (!previous.location().equalsIgnoreCase(payment.location())
                    && interval.compareTo(Duration.ofMinutes(30)) <= 0) {
                score += 25;
                reasons.add("LOCATION_JUMP");
            }
        }
        Decision decision = score >= 75 ? Decision.BLOCKED : score >= 40 ? Decision.FLAGGED : Decision.ALLOWED;
        return new Risk(Math.min(100, score), decision, average, velocity, List.copyOf(reasons));
    }
}
