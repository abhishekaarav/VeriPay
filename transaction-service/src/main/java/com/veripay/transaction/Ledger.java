package com.veripay.transaction;

import com.veripay.payments.ApiError;
import com.veripay.payments.Event;
import com.veripay.payments.Event.Kind;
import com.veripay.payments.EventBus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class Ledger {
    record Transfer(UUID id, UUID sender, UUID recipient, BigDecimal amount, String category, String status,
                    String failure, UUID obligationId, OffsetDateTime createdAt) {}

    private final JdbcClient db;
    private final Outbox outbox;
    private final EventBus events;
    private final Clock clock;
    private final BigDecimal dailyLimit;

    Ledger(JdbcClient db, Outbox outbox, EventBus events, Clock clock,
           @Value("${veripay.daily-limit}") BigDecimal dailyLimit,
           @Value("${veripay.time-zone}") ZoneId zone) {
        this.db = db;
        this.outbox = outbox;
        this.events = events;
        this.clock = clock.withZone(zone);
        this.dailyLimit = dailyLimit;
    }

    UUID resolve(String vpa, UUID actor) {
        UUID user = db.sql("SELECT user_id FROM wallets WHERE vpa=?")
                .param(vpa).query(UUID.class).optional().orElseThrow(ApiError::missing);
        if (actor.equals(user)) {
            throw ApiError.invalid("A different wallet is required");
        }
        return user;
    }

    Receipt transfer(UUID actor, Requests.Transfer request) {
        return reserve(actor, resolve(request.vpa(), actor), request.amount(), request.category(), null,
                request.device(), request.location());
    }

    static boolean withinLimit(BigDecimal spent, BigDecimal amount, BigDecimal limit) {
        return spent.add(amount).compareTo(limit) <= 0;
    }

    Receipt reserve(UUID sender, UUID recipient, BigDecimal amount, Requests.Category category,
                    UUID obligation, String device, String location) {
        BigDecimal balance = db.sql("SELECT balance FROM wallets WHERE user_id=? FOR UPDATE")
                .param(sender).query(BigDecimal.class).single();
        LocalDate today = LocalDate.now(clock);
        BigDecimal spent = db.sql("""
                SELECT coalesce(sum(amount),0) FROM transfers
                WHERE sender=? AND spend_day=? AND status IN ('PENDING','FLAGGED','SUCCEEDED')
                """).params(sender, today).query(BigDecimal.class).single();

        String failure = null;
        if (!withinLimit(spent, amount, dailyLimit)) {
            failure = "DAILY_LIMIT";
        } else if (amount.compareTo(balance) > 0) {
            failure = "INSUFFICIENT_FUNDS";
        }
        String status = failure == null ? "PENDING" : "FAILED";
        UUID id = UUID.randomUUID();
        if (failure == null) {
            changeBalance(sender, amount.negate());
            if (obligation != null) {
                updateObligation(obligation, "PROCESSING");
            }
        }
        db.sql("""
                INSERT INTO transfers(id,sender,recipient,amount,category,status,failure,obligation_id,spend_day)
                VALUES (?,?,?,?,?,?,?,?,?)
                """).params(id, sender, recipient, amount, category.name(), status, failure, obligation, today).update();
        outbox.enqueue(new Event(UUID.randomUUID(), failure == null ? Kind.PAYMENT_PENDING : Kind.PAYMENT_FAILED,
                id, sender, recipient, amount, device, location, clock.instant()));
        return new Receipt(id, status, amount);
    }

    List<Transfer> history(UUID actor) {
        return db.sql("SELECT * FROM transfers WHERE sender=? OR recipient=? ORDER BY created_at DESC LIMIT 100")
                .params(actor, actor).query(Transfer.class).list();
    }

    Transfer get(UUID actor, UUID id) {
        return db.sql("SELECT * FROM transfers WHERE id=? AND (sender=? OR recipient=?)")
                .params(id, actor, actor).query(Transfer.class).optional().orElseThrow(ApiError::missing);
    }

    Transfer lock(UUID id) {
        return db.sql("SELECT * FROM transfers WHERE id=? FOR UPDATE")
                .param(id).query(Transfer.class).optional().orElseThrow(ApiError::missing);
    }

    @KafkaListener(topics = EventBus.FRAUD)
    @Transactional
    public void decide(String payload) {
        Event event = events.decode(payload, EventBus.FRAUD);
        Transfer payment = lock(event.referenceId());
        if (!event.senderId().equals(payment.sender()) || !event.recipientId().equals(payment.recipient())
                || event.amount().compareTo(payment.amount()) != 0) {
            throw new IllegalArgumentException("Fraud decision does not match transfer");
        }
        boolean pending = payment.status().equals("PENDING");
        if (!pending && !payment.status().equals("FLAGGED")) {
            return;
        }
        switch (event.kind()) {
            case FRAUD_FLAGGED -> status(payment.id(), "FLAGGED");
            case FRAUD_BLOCKED, FRAUD_CONFIRMED -> reverse(payment, "BLOCKED", Kind.PAYMENT_FAILED);
            case FRAUD_CLEARED -> settle(payment);
            case FRAUD_ALLOWED -> {
                if (pending) {
                    settle(payment);
                }
            }
            default -> throw new IllegalArgumentException("Invalid decision");
        }
    }

    private void settle(Transfer payment) {
        changeBalance(payment.recipient(), payment.amount());
        status(payment.id(), "SUCCEEDED");
        updateObligation(payment.obligationId(), "PAID");
        emit(payment, Kind.PAYMENT_SUCCEEDED);
    }

    void refund(Transfer payment) {
        if (payment.status().equals("SUCCEEDED")) {
            db.sql("SELECT user_id FROM wallets WHERE user_id IN (?,?) ORDER BY user_id FOR UPDATE")
                    .params(payment.sender(), payment.recipient()).query(UUID.class).list();
            changeBalance(payment.recipient(), payment.amount().negate());
        } else if (!payment.status().equals("FLAGGED")) {
            return;
        }
        reverse(payment, "REFUNDED", Kind.PAYMENT_REFUNDED);
    }

    private void reverse(Transfer payment, String state, Kind kind) {
        changeBalance(payment.sender(), payment.amount());
        status(payment.id(), state);
        updateObligation(payment.obligationId(), "PENDING");
        emit(payment, kind);
    }

    private void changeBalance(UUID id, BigDecimal change) {
        int updated = db.sql("""
                UPDATE wallets SET balance=balance+?, version=version+1
                WHERE user_id=? AND balance+? >= 0
                """).params(change, id, change).update();
        if (updated != 1) {
            throw ApiError.conflict("Insufficient funds to complete balance adjustment");
        }
    }

    private void status(UUID id, String status) {
        db.sql("UPDATE transfers SET status=? WHERE id=?").params(status, id).update();
    }

    private void updateObligation(UUID id, String status) {
        if (id != null) {
            db.sql("UPDATE obligations SET status=? WHERE id=?").params(status, id).update();
        }
    }

    void emit(Transfer payment, Kind kind) {
        outbox.enqueue(new Event(UUID.randomUUID(), kind, payment.id(), payment.sender(), payment.recipient(),
                payment.amount(), null, null, clock.instant()));
    }
}
