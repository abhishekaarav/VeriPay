package com.veripay.wallet.repository;

import com.veripay.wallet.model.RefreshSession;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface RefreshRepository extends JpaRepository<RefreshSession, UUID> {
    @Modifying
    @Query("delete from RefreshSession s where s.id = :id and s.userId = :userId and s.expiresAt > :now")
    int consume(UUID id, UUID userId, Instant now);
}
