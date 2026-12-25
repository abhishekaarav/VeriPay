package com.veripay.fraud;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.veripay.payments.ApiError;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;

class TransactionRiskControllerTest {
    @Test
    void hidesUnownedPaymentsWithoutLookingUpTheTransactionAlone() {
        var repository = mock(AuditRepository.class);
        var user = UUID.randomUUID();
        var payment = UUID.randomUUID();
        var token = Jwt.withTokenValue("access").header("alg", "HS256").subject(user.toString()).build();

        assertThatThrownBy(() -> new TransactionRiskController(repository).assessment(payment, token))
                .isInstanceOfSatisfying(ApiError.class, error ->
                        org.assertj.core.api.Assertions.assertThat(error.status()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(repository).findByIdAndSenderId(payment, user);
        verifyNoMoreInteractions(repository);
    }
}
