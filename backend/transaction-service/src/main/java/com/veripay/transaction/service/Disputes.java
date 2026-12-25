package com.veripay.transaction.service;

import com.veripay.payments.exception.ApiError;
import com.veripay.payments.model.Event.Kind;
import com.veripay.transaction.dto.Receipt;
import com.veripay.transaction.dto.Requests;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
public class Disputes {
    public record Ticket(UUID id, UUID transferId, UUID raisedBy, String reason, String status,
                  UUID reviewedBy, OffsetDateTime reviewedAt) {}

    private final JdbcClient db;
    private final Ledger ledger;

    public Disputes(JdbcClient db, Ledger ledger) {
        this.db = db;
        this.ledger = ledger;
    }

    public Receipt open(UUID actor, Requests.Dispute request) {
        var transfer = ledger.lock(request.transferId());
        if (!actor.equals(transfer.sender())) {
            throw ApiError.missing();
        }
        if (!Set.of("FLAGGED", "FAILED", "BLOCKED").contains(transfer.status())) {
            throw ApiError.conflict("Only flagged or unsuccessful payments can be disputed");
        }
        UUID id = UUID.randomUUID();
        int created = db.sql("""
                INSERT INTO disputes(id, transfer_id, raised_by, reason) VALUES (?,?,?,?)
                ON CONFLICT (transfer_id) DO NOTHING
                """).params(id, transfer.id(), actor, request.reason()).update();
        if (created == 0) {
            throw ApiError.conflict("Dispute already exists");
        }
        ledger.emit(transfer, Kind.DISPUTE_OPENED);
        return new Receipt(id, "OPEN", transfer.amount());
    }

    public List<Ticket> mine(UUID user) {
        return db.sql("SELECT * FROM disputes WHERE raised_by=?").param(user).query(Ticket.class).list();
    }

    public List<Ticket> pending() {
        return db.sql("SELECT * FROM disputes WHERE status='OPEN' LIMIT 100").query(Ticket.class).list();
    }

    public Receipt review(UUID admin, UUID id, Requests.Review review) {
        var ticket = db.sql("SELECT * FROM disputes WHERE id=? FOR UPDATE")
                .param(id).query(Ticket.class).optional().orElseThrow(ApiError::missing);
        if (!ticket.status().equals("OPEN") || admin.equals(ticket.raisedBy())) {
            throw ApiError.conflict("Ticket already reviewed or assigned to its creator");
        }
        var transfer = ledger.lock(ticket.transferId());
        boolean approve = review.decision() == Requests.Decision.APPROVE;
        if (approve) {
            ledger.refund(transfer);
        }
        String status = approve ? "APPROVED" : "REJECTED";
        db.sql("UPDATE disputes SET status=?, reviewed_by=?, reviewed_at=now() WHERE id=?")
                .params(status, admin, id).update();
        ledger.emit(transfer, approve ? Kind.DISPUTE_APPROVED : Kind.DISPUTE_REJECTED);
        return new Receipt(id, status, transfer.amount());
    }
}
