package com.veripay.transaction;

import java.math.BigDecimal;
import java.util.UUID;

record Receipt(UUID id, String status, BigDecimal amount) {}
