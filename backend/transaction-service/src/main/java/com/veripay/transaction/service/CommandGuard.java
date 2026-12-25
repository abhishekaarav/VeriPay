package com.veripay.transaction.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.veripay.payments.exception.ApiError;
import com.veripay.transaction.dto.Receipt;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class CommandGuard {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(CommandGuard.class);
    private static final Pattern KEY = Pattern.compile("[a-zA-Z0-9][a-zA-Z0-9._:-]{0,127}");
    private static final DefaultRedisScript<Long> UNLOCK = new DefaultRedisScript<>("""
            if redis.call('GET', KEYS[1]) == ARGV[1] then return redis.call('DEL', KEYS[1]) end
            return 0
            """, Long.class);
    private final StringRedisTemplate redis;
    private final JdbcClient db;
    private final TransactionTemplate transactions;
    private final ObjectMapper mapper;

    public CommandGuard(StringRedisTemplate redis, JdbcClient db, TransactionTemplate transactions, ObjectMapper mapper) {
        this.redis = redis;
        this.db = db;
        this.transactions = transactions;
        this.mapper = mapper;
    }

    public Receipt run(UUID actor, String key, String action, Object body, Supplier<Receipt> operation) {
        return run(actor, key, action, body, () -> {}, operation);
    }

    public Receipt run(UUID actor, String key, String action, Object body, Runnable authorize, Supplier<Receipt> operation) {
        if (key == null || !KEY.matcher(key).matches()) {
            throw ApiError.invalid("A valid Idempotency-Key is required");
        }
        ObjectNode fields = mapper.valueToTree(body);
        fields.remove("mpin");
        String request = action + ":" + fields;
        String lock = "veripay:command:" + actor + ":" + key;
        String owner = UUID.randomUUID().toString();
        boolean acquired = acquire(lock, owner);
        try {
            var previous = find(actor, key);
            if (previous != null) {
                return previous.replay(request);
            }
            authorize.run();
            return transactions.execute(status -> {
                int inserted = db.sql("""
                        INSERT INTO commands(actor, command_key, request) VALUES (?, ?, ?)
                        ON CONFLICT (actor, command_key) DO NOTHING
                        """).params(actor, key, request).update();
                if (inserted == 0) {
                    return find(actor, key).replay(request);
                }
                Receipt result = operation.get();
                db.sql("""
                        UPDATE commands SET result_id=?, result_status=?, amount=?
                        WHERE actor=? AND command_key=?
                        """).params(result.id(), result.status(), result.amount(), actor, key).update();
                return result;
            });
        } finally {
            if (acquired) {
                try {
                    redis.execute(UNLOCK, List.of(lock), owner);
                } catch (DataAccessException ignored) {
                    LOG.warn("Redis command lock will expire automatically");
                }
            }
        }
    }

    private boolean acquire(String lock, String owner) {
        try {
            if (!Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(lock, owner, java.time.Duration.ofSeconds(45)))) {
                throw ApiError.conflict("Request already in progress");
            }
            return true;
        } catch (DataAccessException unavailable) {
            return false;
        }
    }

    private Stored find(UUID actor, String key) {
        return db.sql("SELECT request, result_id, result_status, amount FROM commands WHERE actor=? AND command_key=?")
                .params(actor, key).query(Stored.class).optional().orElse(null);
    }

    public record Stored(String request, UUID resultId, String resultStatus, java.math.BigDecimal amount) {
        Receipt replay(String fingerprint) {
            if (!request.equals(fingerprint)) {
                throw ApiError.conflict("Idempotency-Key was used for a different request");
            }
            return new Receipt(resultId, resultStatus, amount);
        }
    }
}
