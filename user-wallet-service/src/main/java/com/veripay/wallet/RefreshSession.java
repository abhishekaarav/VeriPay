package com.veripay.wallet;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refresh_sessions")
class RefreshSession {
    @Id
    @GeneratedValue
    private UUID id;
    private UUID userId;
    private Instant expiresAt;

    protected RefreshSession() {}

    RefreshSession(UUID userId, Instant expiresAt) {
        this.userId = userId;
        this.expiresAt = expiresAt;
    }

    UUID id() {
        return id;
    }
}
