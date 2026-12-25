package com.veripay.transaction.service;

import com.veripay.payments.exception.ApiError;
import com.veripay.payments.model.Event;
import com.veripay.transaction.dto.Receipt;
import com.veripay.transaction.dto.Requests;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AutoPay {
    public record Schedule(UUID id, UUID sender, UUID recipient, BigDecimal amount, String frequency,
                    OffsetDateTime nextRun, boolean active) {}

    private final JdbcClient db;
    private final Ledger ledger;
    private final Outbox outbox;
    private final Clock clock;

    public AutoPay(JdbcClient db, Ledger ledger, Outbox outbox, Clock clock) {
        this.db = db;
        this.ledger = ledger;
        this.outbox = outbox;
        this.clock = clock;
    }

    public Receipt create(UUID actor, Requests.Schedule request) {
        UUID id = UUID.randomUUID();
        UUID recipient = ledger.resolve(request.vpa(), actor);
        db.sql("""
                INSERT INTO autopay(id, sender, recipient, amount, frequency, next_run) VALUES (?,?,?,?,?,?)
                """).params(id, actor, recipient, request.amount(), request.frequency().name(), request.nextRun()).update();
        return new Receipt(id, "SCHEDULED", request.amount());
    }

    public List<Schedule> list(UUID actor) {
        return db.sql("SELECT * FROM autopay WHERE sender=? ORDER BY next_run")
                .param(actor).query(Schedule.class).list();
    }

    public Receipt cancel(UUID actor, UUID id) {
        var amount = db.sql("UPDATE autopay SET active=false WHERE id=? AND sender=? RETURNING amount")
                .params(id, actor).query(BigDecimal.class).optional().orElseThrow(ApiError::missing);
        return new Receipt(id, "CANCELLED", amount);
    }

    @Scheduled(fixedDelayString = "${veripay.reminder-poll-ms:15000}")
    @Transactional
    public void remind() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        var due = db.sql("""
                SELECT * FROM autopay WHERE active AND next_run <= ?
                ORDER BY next_run LIMIT 50 FOR UPDATE SKIP LOCKED
                """).param(now).query(Schedule.class).list();
        for (var plan : due) {
            outbox.enqueue(new Event(UUID.randomUUID(), Event.Kind.AUTOPAY_REMINDER, plan.id(), plan.sender(),
                    plan.recipient(), plan.amount(), null, null, clock.instant()));
            var frequency = Requests.Frequency.valueOf(plan.frequency());
            if (frequency == Requests.Frequency.ONCE) {
                db.sql("UPDATE autopay SET active=false WHERE id=?").param(plan.id()).update();
            } else {
                var next = plan.nextRun();
                while (!next.isAfter(now)) {
                    next = switch (frequency) {
                        case DAILY -> next.plusDays(1);
                        case WEEKLY -> next.plusWeeks(1);
                        case MONTHLY -> next.plusMonths(1);
                        case ONCE -> throw new IllegalStateException();
                    };
                }
                db.sql("UPDATE autopay SET next_run=? WHERE id=?").params(next, plan.id()).update();
            }
        }
    }
}
