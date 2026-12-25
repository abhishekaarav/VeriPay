package com.veripay.wallet.service;

import com.veripay.wallet.dto.AuthDto.Tokens;
import com.veripay.wallet.exception.ApiException;
import com.veripay.wallet.model.RefreshSession;
import com.veripay.wallet.model.User;
import com.veripay.wallet.repository.RefreshRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;

@Service
public class TokenService {
    private final JwtEncoder encoder;
    private final JwtDecoder refreshDecoder;
    private final RefreshRepository sessions;
    private final Clock clock;
    private final Duration accessTtl;
    private final Duration refreshTtl;

    public TokenService(JwtEncoder encoder, JwtDecoder refreshDecoder, RefreshRepository sessions, Clock clock,
                 @Value("${veripay.access-ttl}") Duration accessTtl,
                 @Value("${veripay.refresh-ttl}") Duration refreshTtl) {
        this.encoder = encoder;
        this.refreshDecoder = refreshDecoder;
        this.sessions = sessions;
        this.clock = clock;
        this.accessTtl = accessTtl;
        this.refreshTtl = refreshTtl;
    }

    public Tokens issue(User user) {
        Instant now = clock.instant();
        var session = sessions.save(new RefreshSession(user.id(), now.plus(refreshTtl)));
        return new Tokens(sign(user, "access", UUID.randomUUID(), now, accessTtl),
                sign(user, "refresh", session.id(), now, refreshTtl), accessTtl.toSeconds());
    }

    public UUID consume(String value) {
        try {
            var jwt = refreshDecoder.decode(value);
            UUID userId = UUID.fromString(jwt.getSubject());
            if (jwt.getId() == null || sessions.consume(UUID.fromString(jwt.getId()), userId, clock.instant()) != 1) {
                throw ApiException.unauthorized();
            }
            return userId;
        } catch (JwtException | IllegalArgumentException ex) {
            throw ApiException.unauthorized();
        }
    }

    private String sign(User user, String type, UUID id, Instant now, Duration ttl) {
        var claims = JwtClaimsSet.builder()
                .issuer("veripay").subject(user.id().toString()).id(id.toString())
                .issuedAt(now).expiresAt(now.plus(ttl))
                .claim("token_type", type).claim("role", user.role().name()).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
