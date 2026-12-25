package com.veripay.fraud.service;

import com.veripay.fraud.model.Decision;
import com.veripay.fraud.model.FraudAudit;
import com.veripay.fraud.repository.AuditRepository;
import com.veripay.payments.exception.ApiError;
import com.veripay.payments.model.Event;
import com.veripay.payments.model.Event.Kind;
import com.veripay.payments.service.EventBus;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class FraudService {
    private static final Logger LOG = LoggerFactory.getLogger(FraudService.class);
    private final AuditRepository audits;
    private final HybridRiskEngine engine;
    private final Velocity velocity;
    private final EventBus bus;
    private final MongoTemplate mongo;
    private final Clock clock;

    public FraudService(AuditRepository audits, HybridRiskEngine engine, Velocity velocity, EventBus bus,
                 MongoTemplate mongo, Clock clock) {
        this.audits = audits;
        this.engine = engine;
        this.velocity = velocity;
        this.bus = bus;
        this.mongo = mongo;
        this.clock = clock;
    }

    @KafkaListener(topics = EventBus.PAYMENTS)
    public void inspect(String payload) {
        Event event = bus.decode(payload, EventBus.PAYMENTS);
        if (event.kind() != Kind.PAYMENT_PENDING || audits.existsById(event.referenceId())) {
            return;
        }
        if (event.device() == null || event.device().isBlank() || event.location() == null || event.location().isBlank()) {
            throw new IllegalArgumentException("Missing payment context");
        }
        var previous = audits.findFirstBySenderIdOrderByCountDesc(event.senderId()).orElse(null);
        var risk = engine.score(event, velocity.count(event), previous);
        long count = previous == null ? 1 : previous.count() + 1;
        BigDecimal total = previous == null ? event.amount() : previous.total().add(event.amount());
        Kind next = switch (risk.decision()) {
            case ALLOWED -> Kind.FRAUD_ALLOWED;
            case FLAGGED -> Kind.FRAUD_FLAGGED;
            case BLOCKED -> Kind.FRAUD_BLOCKED;
        };
        audits.insert(new FraudAudit(event.referenceId(), event.senderId(), event.recipientId(), event.amount(),
                event.device(), event.location(), event.occurredAt(), clock.instant(), count, total,
                risk, null, event.next(next), null));
    }

    @Scheduled(fixedDelayString = "${veripay.fraud-poll-ms:1000}")
    public void publish() {
        for (var audit : audits.findTop50ByQueuedIsNotNullOrderByAssessedAtAsc()) {
            Event decision = audit.queued();
            try {
                bus.publish(EventBus.FRAUD, decision);
                if (decision.kind() == Kind.FRAUD_FLAGGED || decision.kind() == Kind.FRAUD_BLOCKED) {
                    bus.publish(EventBus.ALERTS, decision);
                }
                var current = Criteria.where("id").is(audit.id()).and("queued.id").is(decision.id());
                mongo.updateFirst(Query.query(current), new Update().unset("queued"), FraudAudit.class);
            } catch (RuntimeException error) {
                LOG.warn("Will retry fraud decision {}", decision.id(), error);
                break;
            }
        }
    }

    public List<FraudAudit> highRisk(int page, int size) {
        return audits.findByRiskDecisionInOrderByOccurredAtDesc(
                List.of(Decision.FLAGGED, Decision.BLOCKED), PageRequest.of(page, size));
    }

    public FraudAudit review(UUID id, UUID admin, FraudAudit.Verdict verdict, String reason) {
        var audit = audits.findById(id).orElseThrow(ApiError::missing);
        if (audit.risk().decision() == Decision.ALLOWED || audit.review() != null || audit.queued() != null) {
            throw ApiError.conflict("Case unavailable for review");
        }
        if (admin.equals(audit.senderId()) || admin.equals(audit.recipientId())) {
            throw ApiError.conflict("Cannot review your own payment");
        }
        var review = new FraudAudit.Review(admin, verdict, reason, clock.instant());
        Kind kind = verdict == FraudAudit.Verdict.CONFIRMED_FRAUD ? Kind.FRAUD_CONFIRMED : Kind.FRAUD_CLEARED;
        Event event = new Event(UUID.randomUUID(), kind, id, audit.senderId(), audit.recipientId(),
                audit.amount(), null, null, clock.instant());
        try {
            return audits.save(audit.reviewed(review, event));
        } catch (OptimisticLockingFailureException conflict) {
            throw ApiError.conflict("Another reviewer updated this case");
        }
    }
}
