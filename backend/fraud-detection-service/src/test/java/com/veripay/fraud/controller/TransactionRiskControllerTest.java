package com.veripay.fraud.controller;

import com.veripay.fraud.repository.AuditRepository;
import com.veripay.payments.exception.ApiError;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

class TransactionRiskControllerTest {
    @Test
    void hidesUnownedPaymentsWithoutLookingUpTheTransactionAlone() {
        var repository = mock(AuditRepository.class);
        var user = UUID.randomUUID();
        var payment = UUID.randomUUID();
        var token = Jwt.withTokenValue("access").header("alg", "HS256").subject(user.toString()).build();

        assertThatThrownBy(() -> new TransactionRiskController(repository).assessment(payment, token))
                .isInstanceOfSatisfying(ApiError.class, error ->
                        assertThat(error.status()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(repository).findByIdAndSenderId(payment, user);
        verifyNoMoreInteractions(repository);
    }
}
