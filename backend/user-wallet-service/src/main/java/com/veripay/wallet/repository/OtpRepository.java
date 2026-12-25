package com.veripay.wallet.repository;

import com.veripay.wallet.model.OtpVerification;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OtpRepository extends JpaRepository<OtpVerification, UUID> {
    Optional<OtpVerification> findByIdAndUserId(UUID id, UUID userId);
}
