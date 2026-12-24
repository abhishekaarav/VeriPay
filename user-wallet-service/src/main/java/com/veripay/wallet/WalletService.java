package com.veripay.wallet;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class WalletService {
    private final WalletRepository wallets;
    private final boolean mockFundsEnabled;

    WalletService(WalletRepository wallets, @Value("${veripay.mock-funds-enabled}") boolean mockFundsEnabled) {
        this.wallets = wallets;
        this.mockFundsEnabled = mockFundsEnabled;
    }

    @Transactional(readOnly = true)
    public Wallet get(UUID userId) {
        return wallets.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Wallet not found"));
    }

    @Transactional
    public Wallet addMockFunds(UUID userId, BigDecimal amount) {
        if (!mockFundsEnabled) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Mock funds are disabled");
        }
        Wallet wallet = get(userId);
        wallet.credit(amount);
        return wallets.saveAndFlush(wallet);
    }
}
