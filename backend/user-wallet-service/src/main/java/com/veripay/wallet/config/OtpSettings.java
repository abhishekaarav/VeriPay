package com.veripay.wallet.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties("veripay.otp")
@Validated
public record OtpSettings(@Min(4) @Max(8) int length,
                   @Min(30) @Max(900) int expirySeconds,
                   @Min(1) @Max(10) int maxAttempts,
                   boolean mockDelivery) {}
