package com.veripay.ai;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
class LocalEmbedding {
    private static final int SIZE = 256;
    private static final List<Set<String>> CONCEPTS = List.of(
            Set.of("refund", "refunds", "refunded", "reversal", "reversed", "reverse", "wapas", "vaapas", "return"),
            Set.of("limit", "limits", "cap", "maximum", "spending", "daily", "roz", "rozana", "seema"),
            Set.of("mpin", "pin", "passcode", "reset", "forgot", "forgotten", "bhool", "bhul"),
            Set.of("otp", "verification", "verify"),
            Set.of("fraud", "scam", "suspicious", "flagged", "blocked", "flag", "dhokha", "risk"),
            Set.of("dispute", "disputes", "chargeback", "complaint", "report", "shikayat", "ticket"),
            Set.of("split", "splits", "splitting", "share", "shares", "divide", "group", "baant", "baatna"),
            Set.of("autopay", "recurring", "schedule", "scheduled", "reminder", "reminders", "automatic"),
            Set.of("timeline", "timelines", "time", "days", "kab", "din", "samay"),
            Set.of("bill", "bills", "expense", "expenses", "hissa"),
            Set.of("failed", "failure", "fail", "unsuccessful"),
            Set.of("collect", "request", "requests", "decline", "accept"));

    static String normalize(String input) {
        return Normalizer.normalize(input, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)
                .replaceAll("\\bauto[ -]+pay\\b", "autopay")
                .replaceAll("\\bm[ -]+pin\\b", "mpin")
                .replaceAll("[^a-z0-9]+", " ").strip();
    }

    float[] embed(String text) {
        float[] vector = new float[SIZE];
        for (String word : normalize(text).split(" ")) {
            for (int i = 0; i < CONCEPTS.size(); i++) {
                if (CONCEPTS.get(i).contains(word)) {
                    vector[i] = 1;
                }
            }
            if (word.length() >= 4) {
                vector[32 + Math.floorMod(word.hashCode(), SIZE - 32)] = 0.12f;
            }
        }
        return vector;
    }

    boolean hasConcept(float[] vector) {
        for (int i = 0; i < CONCEPTS.size(); i++) {
            if (vector[i] > 0) {
                return true;
            }
        }
        return false;
    }

    static String literal(float[] vector) {
        if (vector.length != SIZE) {
            throw new IllegalArgumentException("Expected 256 dimensions");
        }
        return Arrays.toString(vector);
    }
}
