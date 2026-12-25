package com.veripay.wallet.controller;

import com.veripay.wallet.dto.VerificationDto.Mpin;
import com.veripay.wallet.dto.VerificationDto.OtpCode;
import com.veripay.wallet.dto.VerificationDto.Sent;
import com.veripay.wallet.dto.VerificationDto.SetMpin;
import com.veripay.wallet.dto.VerificationDto.Verified;
import com.veripay.wallet.service.MpinService;
import com.veripay.wallet.service.OtpService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class VerificationController {
    private final OtpService otp;
    private final MpinService mpin;

    VerificationController(OtpService otp, MpinService mpin) {
        this.otp = otp;
        this.mpin = mpin;
    }

    @PostMapping("/otp/send")
    Sent send(@AuthenticationPrincipal Jwt jwt) {
        return new Sent(otp.send(UUID.fromString(jwt.getSubject())));
    }

    @PostMapping("/otp/verify")
    Verified verifyOtp(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody OtpCode request) {
        return new Verified(otp.verify(UUID.fromString(jwt.getSubject()), request.otp()));
    }

    @PostMapping("/mpin/set")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void set(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SetMpin request) {
        mpin.set(UUID.fromString(jwt.getSubject()), request.verificationId(), request.mpin());
    }

    @PostMapping("/mpin/verify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void verifyMpin(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Mpin request) {
        mpin.verify(UUID.fromString(jwt.getSubject()), request.mpin());
    }
}
