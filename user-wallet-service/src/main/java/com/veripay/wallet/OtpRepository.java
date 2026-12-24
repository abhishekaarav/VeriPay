package com.veripay.wallet;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface OtpRepository extends JpaRepository<OtpVerification, UUID> {
    Optional<OtpVerification> findByIdAndUserId(UUID id, UUID userId);
}
