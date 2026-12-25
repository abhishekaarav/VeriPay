package com.veripay.transaction.service;

import com.veripay.payments.exception.ApiError;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentRulesTest {
    @Test
    void distributesEveryPaiseEvenWithRemainders() {
        var shares = Obligations.divide(new BigDecimal("100.00"), 3);
        assertThat(shares).containsExactly(new BigDecimal("33.34"), new BigDecimal("33.33"), new BigDecimal("33.33"));
        assertThat(shares.stream().reduce(BigDecimal.ZERO, BigDecimal::add)).isEqualByComparingTo("100");
    }

    @Test
    void rejectsZeroShares() {
        assertThatThrownBy(() -> Obligations.divide(new BigDecimal("0.02"), 3)).isInstanceOf(ApiError.class);
    }

    @Test
    void allowsLimitExactlyAndRejectsEvenOneMorePaise() {
        BigDecimal spent = new BigDecimal("950.50");
        BigDecimal limit = new BigDecimal("1000.00");
        assertThat(Ledger.withinLimit(spent, new BigDecimal("49.50"), limit)).isTrue();
        assertThat(Ledger.withinLimit(spent, new BigDecimal("49.51"), limit)).isFalse();
    }
}
