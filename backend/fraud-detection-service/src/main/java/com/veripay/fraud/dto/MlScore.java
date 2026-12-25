package com.veripay.fraud.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.util.List;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record MlScore(Integer mlRiskScore, Boolean anomalyFlag, List<String> topContributingFeatures) {
    public MlScore {
        if (mlRiskScore == null || mlRiskScore < 0 || mlRiskScore > 100 || anomalyFlag == null
                || topContributingFeatures == null || topContributingFeatures.size() > 6) {
            throw new IllegalArgumentException("Invalid ML response");
        }
        topContributingFeatures = List.copyOf(topContributingFeatures);
    }
}
