package com.veripay.wallet.model;

import com.veripay.wallet.exception.ApiException;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "otp_verifications")
public class OtpVerification {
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

    public OtpVerification(UUID userId, Instant expiresAt) {
        this.userId = userId;
        this.expiresAt = expiresAt;
    }

    public UUID id() {
        return id;
    }

    public void verify(Instant now) {
        if (verifiedAt != null || !now.isBefore(expiresAt)) {
            throw ApiException.invalidOtp();
        }
        verifiedAt = now;
    }

    public void consume(Instant now) {
        if (verifiedAt == null || consumedAt != null || !now.isBefore(expiresAt)) {
            throw ApiException.invalidOtp();
        }
        consumedAt = now;
    }
}
