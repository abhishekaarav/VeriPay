package com.veripay.fraud.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.math.BigDecimal;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record MlFeatures(BigDecimal amount, BigDecimal amountRatioVsAvg, int txCountLastMin,
                         int hourOfDay, boolean isNewDevice, boolean isLocationJump) {}
