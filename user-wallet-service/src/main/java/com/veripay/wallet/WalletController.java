package com.veripay.wallet;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/wallet")
class WalletController {
    record Details(String vpa, BigDecimal balance, String currency) {
        static Details from(Wallet wallet) {
            return new Details(wallet.vpa(), wallet.balance(), "INR");
        }
    }

    record Funds(@NotNull @DecimalMin("0.01") @DecimalMax("100000.00")
                 @Digits(integer = 6, fraction = 2) BigDecimal amount) {}

    private final WalletService wallets;

    WalletController(WalletService wallets) {
        this.wallets = wallets;
    }

    @GetMapping
    @PreAuthorize("#userId == null or hasRole('ADMIN')")
    public Details details(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) UUID userId) {
        return Details.from(wallets.get(userId == null ? UUID.fromString(jwt.getSubject()) : userId));
    }

    @PostMapping("/add-funds")
    Details addFunds(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Funds request) {
        return Details.from(wallets.addMockFunds(UUID.fromString(jwt.getSubject()), request.amount()));
    }
}
