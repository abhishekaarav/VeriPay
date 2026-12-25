package com.veripay.transaction.service;

import com.veripay.payments.exception.ApiError;
import com.veripay.payments.model.Event;
import com.veripay.payments.model.Event.Kind;
import com.veripay.transaction.dto.Receipt;
import com.veripay.transaction.dto.Requests;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
public class Obligations {
    public record Share(UUID id, UUID groupId, String kind, String description, UUID payer, UUID payee,
                 BigDecimal amount, String status) {}

    private final JdbcClient db;
    private final Ledger ledger;
    private final Outbox outbox;
    private final Clock clock;

    public Obligations(JdbcClient db, Ledger ledger, Outbox outbox, Clock clock) {
        this.db = db;
        this.ledger = ledger;
        this.outbox = outbox;
        this.clock = clock;
    }

    public static List<BigDecimal> divide(BigDecimal amount, int count) {
        long paise = amount.movePointRight(2).longValueExact();
        if (count < 2 || paise < count) {
            throw ApiError.invalid("Each share must be at least one paise");
        }
        return IntStream.range(0, count)
                .mapToObj(i -> BigDecimal.valueOf(paise / count + (i < paise % count ? 1 : 0), 2)).toList();
    }

    public Receipt split(UUID owner, Requests.Split split) {
        var members = new ArrayList<UUID>();
        members.add(owner);
        split.participantVpas().forEach(vpa -> members.add(ledger.resolve(vpa, owner)));
        if (new HashSet<>(members).size() != members.size()) {
            throw ApiError.invalid("Duplicate participant");
        }
        var amounts = divide(split.amount(), members.size());
        UUID group = UUID.randomUUID();
        for (int i = 0; i < members.size(); i++) {
            var share = new Share(UUID.randomUUID(), group, "SPLIT", split.description(),
                    members.get(i), owner, amounts.get(i), i == 0 ? "PAID" : "PENDING");
            insert(share);
            if (i > 0) {
                notify(share, Kind.SPLIT_CREATED);
            }
        }
        return new Receipt(group, "OPEN", split.amount());
    }

    public Receipt request(UUID owner, Requests.Collect request) {
        UUID payer = ledger.resolve(request.payerVpa(), owner);
        var share = new Share(UUID.randomUUID(), null, "COLLECT", request.description(),
                payer, owner, request.amount(), "PENDING");
        insert(share);
        notify(share, Kind.COLLECT_REQUESTED);
        return new Receipt(share.id(), share.status(), share.amount());
    }

    private void insert(Share s) {
        db.sql("""
                INSERT INTO obligations(id,group_id,kind,description,payer,payee,amount,status)
                VALUES (?,?,?,?,?,?,?,?)
                """).params(s.id(), s.groupId(), s.kind(), s.description(), s.payer(), s.payee(),
                s.amount(), s.status()).update();
    }

    public List<Share> list(UUID actor, String kind) {
        return db.sql("""
                SELECT * FROM obligations WHERE kind=? AND (payer=? OR payee=?)
                ORDER BY group_id, id
                """).params(kind, actor, actor).query(Share.class).list();
    }

    public List<Share> group(UUID actor, UUID group) {
        var shares = db.sql("""
                SELECT * FROM obligations WHERE group_id=? AND EXISTS (
                    SELECT 1 FROM obligations WHERE group_id=? AND payer=?)
                ORDER BY id
                """).params(group, group, actor).query(Share.class).list();
        if (shares.isEmpty()) {
            throw ApiError.missing();
        }
        return shares;
    }

    public Receipt pay(UUID actor, UUID id, String kind, Requests.Confirm confirmation) {
        Share share = pending(actor, id, kind);
        return ledger.reserve(actor, share.payee(), share.amount(), kind.equals("SPLIT")
                ? Requests.Category.BILLS : Requests.Category.TRANSFER, id, confirmation.device(), confirmation.location());
    }

    public Receipt decline(UUID actor, UUID id) {
        Share share = pending(actor, id, "COLLECT");
        db.sql("UPDATE obligations SET status='DECLINED' WHERE id=?").param(id).update();
        notify(share, Kind.COLLECT_DECLINED);
        return new Receipt(id, "DECLINED", share.amount());
    }

    private Share pending(UUID actor, UUID id, String kind) {
        var share = db.sql("SELECT * FROM obligations WHERE id=? AND payer=? AND kind=? FOR UPDATE")
                .params(id, actor, kind).query(Share.class).optional().orElseThrow(ApiError::missing);
        if (!share.status().equals("PENDING")) {
            throw ApiError.conflict("Share or request is no longer pending");
        }
        return share;
    }

    private void notify(Share share, Kind kind) {
        outbox.enqueue(new Event(UUID.randomUUID(), kind, share.id(), share.payee(), share.payer(),
                share.amount(), null, null, clock.instant()));
    }
}
