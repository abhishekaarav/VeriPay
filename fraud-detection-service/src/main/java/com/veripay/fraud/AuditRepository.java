package com.veripay.fraud;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

interface AuditRepository extends MongoRepository<FraudAudit, UUID> {
    Optional<FraudAudit> findByIdAndSenderId(UUID id, UUID senderId);
    Optional<FraudAudit> findFirstBySenderIdOrderByCountDesc(UUID senderId);
    List<FraudAudit> findByRiskDecisionInOrderByOccurredAtDesc(List<RiskEngine.Decision> decisions, Pageable page);
    List<FraudAudit> findTop50ByQueuedIsNotNullOrderByAssessedAtAsc();
}
