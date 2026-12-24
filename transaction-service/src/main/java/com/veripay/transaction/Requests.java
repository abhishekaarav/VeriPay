package com.veripay.transaction;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

final class Requests {
    private static final String VPA = "[a-z][a-z0-9]{2,31}@veripay";
    private static final String PIN = "[0-9]{4}";

    private Requests() {}

    enum Category { FOOD, BILLS, TRANSFER, SHOPPING }
    enum Frequency { ONCE, DAILY, WEEKLY, MONTHLY }
    enum Decision { APPROVE, REJECT }

    record Transfer(@NotNull @Pattern(regexp = VPA) String vpa,
                    @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
                    @NotNull @Pattern(regexp = PIN) String mpin, @NotNull Category category,
                    @NotBlank @Size(max = 100) String device, @NotBlank @Size(max = 100) String location) {}

    record Confirm(@NotNull @Pattern(regexp = PIN) String mpin,
                   @NotBlank @Size(max = 100) String device, @NotBlank @Size(max = 100) String location) {}

    record Split(@NotBlank @Size(max = 100) String description,
                 @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
                 @NotNull @Size(min = 1, max = 49) List<@NotNull @Pattern(regexp = VPA) String> participantVpas) {}

    record Collect(@NotNull @Pattern(regexp = VPA) String payerVpa,
                   @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
                   @NotBlank @Size(max = 100) String description) {}

    record Schedule(@NotNull @Pattern(regexp = VPA) String vpa,
                    @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
                    @NotNull Frequency frequency, @NotNull @Future OffsetDateTime nextRun) {}

    record Dispute(@NotNull UUID transferId, @NotBlank @Size(max = 500) String reason) {}
    record Review(@NotNull Decision decision) {}
}
