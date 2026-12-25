package com.veripay.wallet.service;

import com.veripay.wallet.exception.ApiException;
import com.veripay.wallet.model.User;
import com.veripay.wallet.repository.UserRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MpinService {
    private static final DefaultRedisScript<Long> ATTEMPT = new DefaultRedisScript<>("""
            local count = redis.call('INCR', KEYS[1])
            if count == 1 then redis.call('EXPIRE', KEYS[1], 300) end
            return count
            """, Long.class);

    private final UserRepository users;
    private final OtpService otp;
    private final PasswordEncoder encoder;
    private final StringRedisTemplate redis;

    public MpinService(UserRepository users, OtpService otp, PasswordEncoder encoder, StringRedisTemplate redis) {
        this.users = users;
        this.otp = otp;
        this.encoder = encoder;
        this.redis = redis;
    }

    @Transactional
    public void set(UUID userId, UUID verificationId, String mpin) {
        otp.consume(userId, verificationId);
        user(userId).setMpinHash(encoder.encode(mpin));
    }

    public void verify(UUID userId, String mpin) {
        String hash = user(userId).mpinHash();
        if (hash == null) {
            throw new ApiException(HttpStatus.CONFLICT, "Set an MPIN first");
        }
        String key = "veripay:mpin-attempts:" + userId;
        Long attempts = redis.execute(ATTEMPT, List.of(key));
        if (attempts == null || attempts > 5) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "MPIN attempt limit reached");
        }
        if (!encoder.matches(mpin, hash)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Incorrect MPIN");
        }
        redis.delete(key);
    }

    private User user(UUID id) {
        return users.findById(id).orElseThrow(ApiException::unauthorized);
    }
}
