package com.veripay.fraud.service;

import com.veripay.fraud.client.MlClient;
import com.veripay.fraud.dto.MlFeatures;
import com.veripay.fraud.model.Decision;
import com.veripay.fraud.model.FraudAudit;
import com.veripay.fraud.model.Risk;
import com.veripay.payments.model.Event;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class HybridRiskEngine {
    private final RiskEngine rules;
    private final MlClient model;
    private final ZoneId zone;

    public HybridRiskEngine(RiskEngine rules, MlClient model, @Value("${veripay.zone}") ZoneId zone) {
        this.rules = rules;
        this.model = model;
        this.zone = zone;
    }

    public Risk score(Event payment, int velocity, FraudAudit previous) {
        Risk baseline = rules.score(payment, velocity, previous);
        var ratio = baseline.average().signum() == 0 ? BigDecimal.ONE
                : payment.amount().divide(baseline.average(), 6, RoundingMode.HALF_UP);
        var features = new MlFeatures(payment.amount(), ratio, velocity, payment.occurredAt().atZone(zone).getHour(),
                baseline.reasons().contains("NEW_DEVICE"), baseline.reasons().contains("LOCATION_JUMP"));
        return model.score(features).map(ml -> {
            int score = baseline.score();
            var reasons = new ArrayList<>(baseline.reasons());
            if (ml.anomalyFlag()) {
                score = Math.max(score, Math.round((score + ml.mlRiskScore()) / 2f));
                reasons.add("ML_ANOMALY");
            }
            return new Risk(score, Decision.at(score), baseline.average(), velocity, List.copyOf(reasons),
                    baseline.score(), ml.mlRiskScore(), ml.topContributingFeatures());
        }).orElse(baseline);
    }
}
