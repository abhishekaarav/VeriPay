package com.veripay.transaction.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record Receipt(UUID id, String status, BigDecimal amount) {}
