package com.veripay.transaction.service;

import com.veripay.payments.model.Event;
import com.veripay.payments.service.EventBus;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class Outbox {
    private static final Logger LOG = LoggerFactory.getLogger(Outbox.class);
    private final JdbcClient db;
    private final EventBus events;
    private final TransactionTemplate transactions;

    public Outbox(JdbcClient db, EventBus events, TransactionTemplate transactions) {
        this.db = db;
        this.events = events;
        this.transactions = transactions;
    }

    public void enqueue(Event event) {
        db.sql("INSERT INTO payment_outbox(event_id,payload) VALUES (?,?)")
                .params(event.id(), events.encode(event)).update();
    }

    @Scheduled(fixedDelayString = "${veripay.outbox-poll-ms:1000}")
    public void relay() {
        for (int i = 0; i < 50; i++) {
            if (!Boolean.TRUE.equals(transactions.execute(status -> publishOne()))) {
                break;
            }
        }
    }

    private boolean publishOne() {
        var next = db.sql("""
                SELECT event_id, payload FROM payment_outbox
                WHERE published_at IS NULL AND available_at <= now()
                ORDER BY available_at, created_at LIMIT 1 FOR UPDATE SKIP LOCKED
                """).query(Entry.class).optional();
        if (next.isEmpty()) {
            return false;
        }
        Entry row = next.get();
        try {
            events.publish(EventBus.PAYMENTS, events.decode(row.payload(), EventBus.PAYMENTS));
        } catch (RuntimeException failure) {
            LOG.warn("Will retry outbox event {}", row.eventId(), failure);
            db.sql("""
                    UPDATE payment_outbox SET attempts=attempts+1,
                        available_at=clock_timestamp()+least(300, 2*(attempts+1))*interval '1 second'
                    WHERE event_id=?
                    """).param(row.eventId()).update();
            return false;
        }
        db.sql("UPDATE payment_outbox SET published_at=now() WHERE event_id=?").param(row.eventId()).update();
        return true;
    }

    private record Entry(UUID eventId, String payload) {}
}
