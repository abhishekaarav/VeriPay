package com.veripay.transaction.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record Transfer(UUID id, UUID sender, UUID recipient, BigDecimal amount, String category, String status,
                    String failure, UUID obligationId, OffsetDateTime createdAt) {}
