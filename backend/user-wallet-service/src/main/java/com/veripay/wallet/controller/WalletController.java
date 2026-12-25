package com.veripay.wallet.controller;

import com.veripay.wallet.dto.WalletDto.Details;
import com.veripay.wallet.dto.WalletDto.Funds;
import com.veripay.wallet.service.WalletService;
import jakarta.validation.Valid;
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
public class WalletController {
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
