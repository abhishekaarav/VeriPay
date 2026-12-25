package com.veripay.wallet.dto;

import com.veripay.wallet.model.Vpa;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public final class AuthDto {
    private AuthDto() {}

    public record Register(@NotBlank @Size(max = 80) String name,
                    @NotBlank @Email @Size(max = 254) String email,
                    @NotBlank @Size(min = 8, max = 72) String password,
                    @Pattern(regexp = Vpa.PATTERN) String vpa) {}

    public record Google(@NotBlank @Size(max = 8192) String credential) {}

    public record Profile(String name, boolean mpinSet) {}

    public record Login(@NotBlank @Email @Size(max = 254) String email,
                 @NotBlank @Size(max = 72) String password) {}

    public record Refresh(@NotBlank @Size(max = 4096) String refreshToken) {}

    public record Registered(UUID userId, String vpa) {}

    public record Tokens(String accessToken, String refreshToken, long expiresInSeconds) {}
}
