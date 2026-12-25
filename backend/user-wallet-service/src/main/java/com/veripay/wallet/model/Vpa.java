package com.veripay.wallet.model;

import java.util.Locale;
import java.util.UUID;

public final class Vpa {
    public static final String PATTERN = "[a-z][a-z0-9]{2,31}@veripay";

    private Vpa() {}

    public static String generate(String name) {
        String base = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        if (base.isEmpty() || !Character.isLetter(base.charAt(0))) {
            base = "user";
        }
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return base.substring(0, Math.min(base.length(), 20)) + suffix + "@veripay";
    }
}
