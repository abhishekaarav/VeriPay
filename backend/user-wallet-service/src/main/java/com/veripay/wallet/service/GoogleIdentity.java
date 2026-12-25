package com.veripay.wallet.service;

import com.veripay.wallet.exception.ApiException;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

@Component
public class GoogleIdentity {
    private static final Set<String> ISSUERS = Set.of("accounts.google.com", "https://accounts.google.com");
    private final String clientId;
    private final NimbusJwtDecoder decoder;

    public record Account(String subject, String email, String name) {}

    public GoogleIdentity(@Value("${GOOGLE_CLIENT_ID:}") String clientId) {
        this.clientId = clientId;
        this.decoder = clientId.isBlank() ? null
                : NimbusJwtDecoder.withJwkSetUri("https://www.googleapis.com/oauth2/v3/certs").build();
    }

    public Account verify(String credential) {
        if (decoder == null) {
            throw ApiException.unauthorized();
        }
        try {
            var jwt = decoder.decode(credential);
            String subject = jwt.getSubject();
            String email = jwt.getClaimAsString("email");
            String name = jwt.getClaimAsString("name");
            if (jwt.getExpiresAt() == null || jwt.getAudience() == null || !jwt.getAudience().contains(clientId)
                    || !ISSUERS.contains(jwt.getClaimAsString("iss"))
                    || !Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))
                    || subject == null || subject.isBlank() || subject.length() > 255
                    || email == null || !email.contains("@") || email.length() > 254) {
                throw ApiException.unauthorized();
            }
            if (name == null || name.isBlank() || name.length() > 80) {
                name = "VeriPay user";
            }
            return new Account(subject, email.toLowerCase(Locale.ROOT), name);
        } catch (JwtException | IllegalArgumentException ex) {
            throw ApiException.unauthorized();
        }
    }
}
