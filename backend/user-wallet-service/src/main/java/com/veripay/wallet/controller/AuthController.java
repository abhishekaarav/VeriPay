package com.veripay.wallet.controller;

import com.veripay.wallet.dto.AuthDto.Google;
import com.veripay.wallet.dto.AuthDto.Login;
import com.veripay.wallet.dto.AuthDto.Profile;
import com.veripay.wallet.dto.AuthDto.Refresh;
import com.veripay.wallet.dto.AuthDto.Register;
import com.veripay.wallet.dto.AuthDto.Registered;
import com.veripay.wallet.dto.AuthDto.Tokens;
import com.veripay.wallet.service.AuthService;
import com.veripay.wallet.service.GoogleIdentity;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    private final GoogleIdentity google;

    AuthController(AuthService auth, GoogleIdentity google) {
        this.google = google;
        this.auth = auth;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    Registered register(@Valid @RequestBody Register request) {
        return auth.register(request);
    }

    @PostMapping("/login")
    Tokens login(@Valid @RequestBody Login request) {
        return auth.login(request);
    }

    @PostMapping("/google")
    Tokens google(@Valid @RequestBody Google request) {
        return auth.google(google.verify(request.credential()));
    }

    @GetMapping("/me")
    Profile me(@AuthenticationPrincipal Jwt jwt) {
        return auth.profile(UUID.fromString(jwt.getSubject()));
    }

    @PostMapping("/refresh")
    Tokens refresh(@Valid @RequestBody Refresh request) {
        return auth.refresh(request.refreshToken());
    }
}
