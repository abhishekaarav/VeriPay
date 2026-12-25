package com.veripay.fraud.dto;

import com.veripay.fraud.model.Decision;
import com.veripay.fraud.model.FraudAudit;
import java.util.List;
import java.util.UUID;

public record Assessment(UUID transactionId, Decision decision, int score,
                      List<String> signals, FraudAudit.Verdict review) {}
