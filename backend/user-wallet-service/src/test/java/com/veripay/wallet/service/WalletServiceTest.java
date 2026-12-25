package com.veripay.wallet.service;

import com.veripay.wallet.exception.ApiException;
import com.veripay.wallet.exception.GlobalExceptionHandler;
import com.veripay.wallet.model.Wallet;
import com.veripay.wallet.repository.WalletRepository;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class WalletServiceTest {
    private final WalletRepository wallets = mock(WalletRepository.class);
    private final WalletService service = new WalletService(wallets, true);
    private final UUID id = UUID.randomUUID();

    @Test
    void staleVersionSurfacesAsConflictWithoutReplayingCredit() {
        var wallet = new Wallet(id, "amy@veripay");
        when(wallets.findByUserId(id)).thenReturn(Optional.of(wallet));
        when(wallets.saveAndFlush(wallet)).thenThrow(new ObjectOptimisticLockingFailureException(Wallet.class, id));
        assertThatThrownBy(() -> service.addMockFunds(id, new BigDecimal("2.50")))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        verify(wallets).saveAndFlush(wallet);
        assertThat(new GlobalExceptionHandler().concurrentUpdate().getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
    }

    @Test
    void mockCreditsAreDisabledByDefaultOutsideLocalTesting() {
        assertThatThrownBy(() -> new WalletService(wallets, false).addMockFunds(id, BigDecimal.TEN))
                .isInstanceOf(ApiException.class);
        verifyNoInteractions(wallets);
    }

    @Test
    void rejectsNonPositiveAndFractionalPaise() {
        var wallet = new Wallet(id, "amy@veripay");
        assertThatThrownBy(() -> wallet.credit(BigDecimal.ZERO)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> wallet.credit(new BigDecimal("-1"))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> wallet.credit(new BigDecimal("0.001"))).isInstanceOf(IllegalArgumentException.class);
        assertThat(wallet.balance()).isZero();
    }
}
