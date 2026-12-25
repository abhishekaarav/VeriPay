package com.veripay.wallet.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;

public final class VerificationDto {
    private VerificationDto() {}

    public record OtpCode(@NotNull @Pattern(regexp = "[0-9]{4,8}") String otp) {}

    public record Sent(int expiresInSeconds) {}

    public record Verified(UUID verificationId) {}

    public record SetMpin(@NotNull UUID verificationId, @NotNull @Pattern(regexp = "[0-9]{4}") String mpin) {}

    public record Mpin(@NotNull @Pattern(regexp = "[0-9]{4}") String mpin) {}
}
