package com.veripay.wallet.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

@Component
public class OtpStore {
    private static final DefaultRedisScript<Long> SAVE = new DefaultRedisScript<>("""
            if redis.call('TTL', KEYS[1]) > tonumber(ARGV[2]) - 30 then return 0 end
            redis.call('HSET', KEYS[1], 'challenge', ARGV[1], 'attempts', 0)
            redis.call('EXPIRE', KEYS[1], ARGV[2])
            return 1
            """, Long.class);

    private static final DefaultRedisScript<Long> VERIFY = new DefaultRedisScript<>("""
            if redis.call('HGET', KEYS[1], 'challenge') ~= ARGV[1] then return 0 end
            if ARGV[2] == 'true' then
                redis.call('DEL', KEYS[1])
                return 1
            end
            if redis.call('HINCRBY', KEYS[1], 'attempts', 1) >= tonumber(ARGV[3]) then
                redis.call('DEL', KEYS[1])
            end
            return 0
            """, Long.class);

    private final StringRedisTemplate redis;

    public OtpStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public boolean save(UUID userId, String challenge, int ttl) {
        return Long.valueOf(1).equals(redis.execute(SAVE, List.of(key(userId)), challenge, Integer.toString(ttl)));
    }

    public String read(UUID userId) {
        return redis.<String, String>opsForHash().get(key(userId), "challenge");
    }

    public boolean verify(UUID userId, String challenge, boolean matches, int maxAttempts) {
        return Long.valueOf(1).equals(redis.execute(VERIFY, List.of(key(userId)), challenge,
                Boolean.toString(matches), Integer.toString(maxAttempts)));
    }

    private String key(UUID userId) {
        return "veripay:otp:" + userId;
    }
}
