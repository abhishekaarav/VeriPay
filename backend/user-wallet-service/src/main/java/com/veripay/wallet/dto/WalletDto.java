package com.veripay.wallet.dto;

import com.veripay.wallet.model.Wallet;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public final class WalletDto {
    private WalletDto() {}

    public record Details(String vpa, BigDecimal balance, String currency) {
        public static Details from(Wallet wallet) {
            return new Details(wallet.vpa(), wallet.balance(), "INR");
        }
    }

    public record Funds(@NotNull @DecimalMin("0.01") @DecimalMax("100000.00")
                 @Digits(integer = 6, fraction = 2) BigDecimal amount) {}
}
