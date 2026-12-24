package com.veripay.wallet;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "otp_verifications")
class OtpVerification {
    @Id
    @GeneratedValue
    private UUID id;
    private UUID userId;
    private Instant expiresAt;
    private Instant verifiedAt;
    private Instant consumedAt;

    @Version
    private long version;

    protected OtpVerification() {}

    OtpVerification(UUID userId, Instant expiresAt) {
        this.userId = userId;
        this.expiresAt = expiresAt;
    }

    UUID id() {
        return id;
    }

    void verify(Instant now) {
        if (verifiedAt != null || !now.isBefore(expiresAt)) {
            throw ApiException.invalidOtp();
        }
        verifiedAt = now;
    }

    void consume(Instant now) {
        if (verifiedAt == null || consumedAt != null || !now.isBefore(expiresAt)) {
            throw ApiException.invalidOtp();
        }
        consumedAt = now;
    }
}
