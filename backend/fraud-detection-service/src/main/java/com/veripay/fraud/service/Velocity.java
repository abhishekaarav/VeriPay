package com.veripay.fraud.service;

import com.veripay.payments.model.Event;
import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

@Component
public class Velocity {
    private static final DefaultRedisScript<Long> COUNT = new DefaultRedisScript<>("""
            local now = tonumber(ARGV[1])
            redis.call('ZREMRANGEBYSCORE', KEYS[1], '-inf', now - 60000)
            redis.call('ZADD', KEYS[1], now, ARGV[2])
            redis.call('EXPIRE', KEYS[1], 120)
            return redis.call('ZCOUNT', KEYS[1], now - 60000, now)
            """, Long.class);
    private final StringRedisTemplate redis;

    public Velocity(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public int count(Event event) {
        Long count = redis.execute(COUNT, List.of("veripay:velocity:" + event.senderId()),
                Long.toString(event.occurredAt().toEpochMilli()), event.referenceId().toString());
        if (count == null) {
            throw new IllegalStateException("Velocity counter unavailable");
        }
        return Math.toIntExact(count);
    }
}
