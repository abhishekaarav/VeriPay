package com.veripay.wallet.service;

import com.veripay.wallet.config.OtpSettings;
import com.veripay.wallet.exception.ApiException;
import com.veripay.wallet.model.OtpVerification;
import com.veripay.wallet.repository.OtpRepository;
import com.veripay.wallet.repository.OtpStore;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OtpServiceTest {
    @Mock OtpRepository records;
    @Mock OtpStore store;
    @Mock PasswordEncoder encoder;
    private final UUID userId = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final Instant now = Instant.parse("2026-01-01T00:00:00Z");
    private OtpService otp;

    @BeforeEach
    void setUp() {
        otp = new OtpService(records, store, encoder, new OtpSettings(6, 300, 5, true),
                Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void storesOnlyHashWithConfiguredTtl() {
        var record = mock(OtpVerification.class);
        when(record.id()).thenReturn(id);
        when(records.saveAndFlush(any())).thenReturn(record);
        when(encoder.encode(argThat(code -> code != null && code.toString().matches("[0-9]{6}")))).thenReturn("hash");
        when(store.save(userId, id + ":hash", 300)).thenReturn(true);
        assertThat(otp.send(userId)).isEqualTo(300);
        verify(store).save(userId, id + ":hash", 300);
    }

    @Test
    void expiredOrMissingCodeCannotBeVerified() {
        assertThatThrownBy(() -> otp.verify(userId, "123456")).isInstanceOf(ApiException.class);
        verifyNoInteractions(records, encoder);
    }

    @Test
    void wrongCodeCostsAnAttemptWithoutCreatingProof() {
        when(store.read(userId)).thenReturn(id + ":hash");
        assertThatThrownBy(() -> otp.verify(userId, "999999")).isInstanceOf(ApiException.class);
        verify(store).verify(userId, id + ":hash", false, 5);
        verifyNoInteractions(records);
    }

    @Test
    void onlyWinnerOfAtomicRedisCheckCanVerify() {
        var record = mock(OtpVerification.class);
        when(record.id()).thenReturn(id);
        when(store.read(userId)).thenReturn(id + ":hash");
        when(encoder.matches("000007", "hash")).thenReturn(true);
        when(store.verify(userId, id + ":hash", true, 5)).thenReturn(true, false);
        when(records.findByIdAndUserId(id, userId)).thenReturn(Optional.of(record));
        assertThat(otp.verify(userId, "000007")).isEqualTo(id);
        assertThatThrownBy(() -> otp.verify(userId, "000007")).isInstanceOf(ApiException.class);
        verify(record).verify(now);
    }

    @Test
    void proofRequiresVerificationAndIsSingleUseAndTimeBound() {
        var proof = new OtpVerification(userId, now.plusSeconds(30));
        assertThatThrownBy(() -> proof.consume(now)).isInstanceOf(ApiException.class);
        proof.verify(now);
        proof.consume(now.plusSeconds(1));
        assertThatThrownBy(() -> proof.consume(now.plusSeconds(2))).isInstanceOf(ApiException.class);
        var expired = new OtpVerification(userId, now.plusSeconds(30));
        expired.verify(now);
        assertThatThrownBy(() -> expired.consume(now.plusSeconds(30))).isInstanceOf(ApiException.class);
    }
}
