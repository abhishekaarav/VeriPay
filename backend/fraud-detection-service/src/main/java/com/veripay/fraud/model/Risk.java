package com.veripay.fraud.model;

import java.math.BigDecimal;
import java.util.List;

public record Risk(int score, Decision decision, BigDecimal average, int velocity, List<String> reasons,
                   Integer ruleScore, Integer mlScore, List<String> mlFeatures) {
}
