package com.veripay.wallet.service;

import com.veripay.wallet.config.WalletSecurity;
import com.veripay.wallet.exception.ApiException;
import com.veripay.wallet.model.RefreshSession;
import com.veripay.wallet.model.Role;
import com.veripay.wallet.model.User;
import com.veripay.wallet.repository.RefreshRepository;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TokenServiceTest {
    private final WalletSecurity security = new WalletSecurity();
    private final RefreshRepository sessions = mock(RefreshRepository.class);
    private final UUID userId = UUID.randomUUID();
    private final UUID sessionId = UUID.randomUUID();

    @Test
    void realSignedTokensEnforcePurposeAndRotateOnce() {
        var key = security.signingKey("local-only-test-key-with-32-bytes-or-more");
        var service = new TokenService(security.encoder(key), security.refreshDecoder(key), sessions,
                Clock.systemUTC(), Duration.ofMinutes(15), Duration.ofDays(7));
        var session = mock(RefreshSession.class);
        var user = mock(User.class);
        when(user.id()).thenReturn(userId);
        when(user.role()).thenReturn(Role.ROLE_USER);
        when(session.id()).thenReturn(sessionId);
        when(sessions.save(any())).thenReturn(session);
        when(sessions.consume(eq(sessionId), eq(userId), any())).thenReturn(1, 0);

        var pair = service.issue(user);
        var decoder = security.decoder(key, "access");
        assertThat(decoder.decode(pair.accessToken()).getSubject()).isEqualTo(userId.toString());
        assertThatThrownBy(() -> decoder.decode(pair.refreshToken())).isInstanceOf(JwtException.class);
        assertThatThrownBy(() -> service.consume(pair.accessToken())).isInstanceOf(ApiException.class);
        assertThat(service.consume(pair.refreshToken())).isEqualTo(userId);
        assertThatThrownBy(() -> service.consume(pair.refreshToken())).isInstanceOf(ApiException.class);
    }

    @Test
    void weakSigningKeyIsRejected() {
        assertThatThrownBy(() -> security.signingKey("too-short")).isInstanceOf(IllegalArgumentException.class);
    }
}
