package com.veripay.wallet.service;

import com.veripay.wallet.config.OtpSettings;
import com.veripay.wallet.exception.ApiException;
import com.veripay.wallet.model.OtpVerification;
import com.veripay.wallet.repository.OtpRepository;
import com.veripay.wallet.repository.OtpStore;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@EnableConfigurationProperties(OtpSettings.class)
@Transactional
public class OtpService {
    private static final Logger LOG = LoggerFactory.getLogger(OtpService.class);
    private final SecureRandom random = new SecureRandom();
    private final OtpRepository records;
    private final OtpStore store;
    private final PasswordEncoder encoder;
    private final OtpSettings settings;
    private final Clock clock;

    public OtpService(OtpRepository records, OtpStore store, PasswordEncoder encoder, OtpSettings settings, Clock clock) {
        this.records = records;
        this.store = store;
        this.encoder = encoder;
        this.settings = settings;
        this.clock = clock;
    }

    public int send(UUID userId) {
        if (!settings.mockDelivery()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Local OTP delivery is disabled");
        }
        int ttl = settings.expirySeconds();
        String code = String.format(Locale.ROOT, "%0" + settings.length() + "d",
                random.nextInt((int) Math.pow(10, settings.length())));
        var record = records.saveAndFlush(new OtpVerification(userId, clock.instant().plusSeconds(ttl)));
        if (!store.save(userId, record.id() + ":" + encoder.encode(code), ttl)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Wait 30 seconds before requesting another OTP");
        }
        LOG.info("Local mock OTP for {} is {}", userId, code);
        return ttl;
    }

    public UUID verify(UUID userId, String code) {
        String challenge = store.read(userId);
        if (challenge == null) {
            throw ApiException.invalidOtp();
        }
        String[] parts = challenge.split(":", 2);
        boolean matches = encoder.matches(code, parts[1]);
        if (!store.verify(userId, challenge, matches, settings.maxAttempts())) {
            throw ApiException.invalidOtp();
        }
        var record = find(userId, UUID.fromString(parts[0]));
        record.verify(clock.instant());
        return record.id();
    }

    public void consume(UUID userId, UUID verificationId) {
        find(userId, verificationId).consume(clock.instant());
    }

    private OtpVerification find(UUID userId, UUID id) {
        return records.findByIdAndUserId(id, userId).orElseThrow(ApiException::invalidOtp);
    }
}
