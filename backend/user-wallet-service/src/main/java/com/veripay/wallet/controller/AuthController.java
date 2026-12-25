package com.veripay.wallet.controller;

import com.veripay.wallet.dto.AuthDto.Login;
import com.veripay.wallet.dto.AuthDto.Refresh;
import com.veripay.wallet.dto.AuthDto.Register;
import com.veripay.wallet.dto.AuthDto.Registered;
import com.veripay.wallet.dto.AuthDto.Tokens;
import com.veripay.wallet.service.AuthService;
import jakarta.validation.Valid;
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

    AuthController(AuthService auth) {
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

    @PostMapping("/refresh")
    Tokens refresh(@Valid @RequestBody Refresh request) {
        return auth.refresh(request.refreshToken());
    }
}
