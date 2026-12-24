package com.veripay.wallet;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
class VerificationController {
    record OtpCode(@NotNull @Pattern(regexp = "[0-9]{4,8}") String otp) {}

    record Sent(int expiresInSeconds) {}

    record Verified(UUID verificationId) {}

    record SetMpin(@NotNull UUID verificationId, @NotNull @Pattern(regexp = "[0-9]{4}") String mpin) {}

    record Mpin(@NotNull @Pattern(regexp = "[0-9]{4}") String mpin) {}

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
