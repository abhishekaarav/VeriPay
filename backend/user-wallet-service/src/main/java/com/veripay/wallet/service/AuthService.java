package com.veripay.wallet.service;

import com.veripay.wallet.dto.AuthDto.Login;
import com.veripay.wallet.dto.AuthDto.Profile;
import com.veripay.wallet.dto.AuthDto.Register;
import com.veripay.wallet.dto.AuthDto.Registered;
import com.veripay.wallet.dto.AuthDto.Tokens;
import com.veripay.wallet.exception.ApiException;
import com.veripay.wallet.model.User;
import com.veripay.wallet.model.Vpa;
import com.veripay.wallet.model.Wallet;
import com.veripay.wallet.repository.UserRepository;
import com.veripay.wallet.repository.WalletRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthService {
    private final UserRepository users;
    private final WalletRepository wallets;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final String dummyHash;

    public AuthService(UserRepository users, WalletRepository wallets, PasswordEncoder encoder, TokenService tokens) {
        this.users = users;
        this.wallets = wallets;
        this.encoder = encoder;
        this.tokens = tokens;
        this.dummyHash = encoder.encode(UUID.randomUUID().toString());
    }

    public Registered register(Register request) {
        checkPasswordLength(request.password());
        String email = request.email().toLowerCase(Locale.ROOT);
        String vpa = request.vpa() == null ? Vpa.generate(request.name()) : request.vpa();
        if (users.existsByEmail(email) || wallets.existsByVpa(vpa)) {
            throw ApiException.conflict();
        }
        var user = users.save(new User(request.name().strip(), email, encoder.encode(request.password())));
        wallets.saveAndFlush(new Wallet(user.id(), vpa));
        return new Registered(user.id(), vpa);
    }

    public Tokens login(Login request) {
        checkPasswordLength(request.password());
        var user = users.findByEmail(request.email().toLowerCase(Locale.ROOT));
        if (!encoder.matches(request.password(), user.map(User::passwordHash).orElse(dummyHash)) || user.isEmpty()) {
            throw ApiException.unauthorized();
        }
        return tokens.issue(user.get());
    }

    public Profile profile(UUID id) {
        var user = users.findById(id).orElseThrow(ApiException::unauthorized);
        return new Profile(user.name(), user.mpinHash() != null);
    }

    public Tokens google(GoogleIdentity.Account account) {
        var user = users.findByGoogleSubject(account.subject()).orElseGet(() -> {
            if (users.existsByEmail(account.email())) {
                throw ApiException.conflict();
            }
            var saved = users.save(User.fromGoogle(account.name(), account.email(),
                    encoder.encode(UUID.randomUUID().toString()), account.subject()));
            wallets.saveAndFlush(new Wallet(saved.id(), Vpa.generate(account.name())));
            return saved;
        });
        return tokens.issue(user);
    }

    public Tokens refresh(String refreshToken) {
        UUID userId = tokens.consume(refreshToken);
        return tokens.issue(users.findById(userId).orElseThrow(ApiException::unauthorized));
    }

    private void checkPasswordLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password exceeds 72 UTF-8 bytes");
        }
    }
}
