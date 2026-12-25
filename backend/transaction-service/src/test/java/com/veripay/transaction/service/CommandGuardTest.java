package com.veripay.transaction.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.veripay.payments.exception.ApiError;
import com.veripay.transaction.dto.Receipt;
import com.veripay.transaction.dto.Requests;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CommandGuardTest {
    @Mock StringRedisTemplate redis;
    @Mock ValueOperations<String, String> values;
    @Mock JdbcClient db;
    @Mock JdbcClient.MappedQuerySpec<CommandGuard.Stored> results;
    @Mock TransactionTemplate transactions;
    @Mock Supplier<Receipt> debit;
    @Mock Runnable verifyMpin;

    private final UUID actor = UUID.randomUUID();
    private final Requests.Confirm body = new Requests.Confirm("4321", "phone", "Delhi");
    private CommandGuard guard;

    @BeforeEach
    void setUp() {
        guard = new CommandGuard(redis, db, transactions, new ObjectMapper());
    }

    @Test
    void missingOrBlankKeyNeverStartsPayment() {
        assertThatThrownBy(() -> guard.run(actor, " ", "pay", body, debit)).isInstanceOf(ApiError.class);
        assertThatThrownBy(() -> guard.run(actor, null, "pay", body, debit)).isInstanceOf(ApiError.class);
        verifyNoInteractions(debit, redis, db, transactions);
    }

    @Test
    void concurrentRedisOwnerPreventsSecondDebit() {
        when(redis.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);
        assertThatThrownBy(() -> guard.run(actor, "same", "pay", body, verifyMpin, debit))
                .isInstanceOf(ApiError.class);
        verifyNoInteractions(verifyMpin, debit, transactions);
    }

    @Test
    void databaseReplayReturnsOriginalReceiptAndRejectsRebinding() {
        when(redis.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        var sql = mock(JdbcClient.StatementSpec.class, RETURNS_SELF);
        when(db.sql(startsWith("SELECT request"))).thenReturn(sql);
        when(sql.query(CommandGuard.Stored.class)).thenReturn(results);
        var stored = new CommandGuard.Stored("pay:{\"device\":\"phone\",\"location\":\"Delhi\"}",
                UUID.randomUUID(), "PENDING", BigDecimal.TEN);
        when(results.optional()).thenReturn(Optional.of(stored));
        var replay = guard.run(actor, "same", "pay", body, verifyMpin, debit);
        assertThat(replay.id()).isEqualTo(stored.resultId());
        assertThatThrownBy(() -> guard.run(actor, "same", "other", body, verifyMpin, debit))
                .isInstanceOf(ApiError.class);
        verifyNoInteractions(verifyMpin, debit, transactions);
    }
}
