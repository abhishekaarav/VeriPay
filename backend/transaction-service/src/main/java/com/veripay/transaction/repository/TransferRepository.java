package com.veripay.transaction.repository;

import com.veripay.payments.exception.ApiError;
import com.veripay.transaction.model.Transfer;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class TransferRepository {
    private final JdbcClient db;

    public TransferRepository(JdbcClient db) {
        this.db = db;
    }

    public List<Transfer> history(UUID actor) {
        return db.sql("SELECT * FROM transfers WHERE sender=? OR recipient=? ORDER BY created_at DESC LIMIT 100")
                .params(actor, actor).query(Transfer.class).list();
    }

    public Transfer get(UUID actor, UUID id) {
        return db.sql("SELECT * FROM transfers WHERE id=? AND (sender=? OR recipient=?)")
                .params(id, actor, actor).query(Transfer.class).optional().orElseThrow(ApiError::missing);
    }

    public Transfer lock(UUID id) {
        return db.sql("SELECT * FROM transfers WHERE id=? FOR UPDATE")
                .param(id).query(Transfer.class).optional().orElseThrow(ApiError::missing);
    }
}
