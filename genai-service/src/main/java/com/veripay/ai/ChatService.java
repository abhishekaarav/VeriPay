package com.veripay.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
class ChatService {
    record Reply(Language language, String answer, List<PolicyIndex.Source> sources, LiveContext.Snapshot context) {}

    private final PolicyService policies;
    private final LiveContext context;

    ChatService(PolicyService policies, LiveContext context) {
        this.policies = policies;
        this.context = context;
    }

    Reply respond(String message, Language requested, Jwt jwt) {
        Language language = Language.choose(message, requested);
        var policy = policies.answer(message, language);
        var snapshot = context.gather(message, jwt);
        var parts = new ArrayList<String>();
        if (!policy.text().isBlank()) {
            parts.add(policy.text());
        }
        if (snapshot.wallet() != null) {
            String balance = snapshot.wallet().currency() + " " + snapshot.wallet().balance().toPlainString();
            parts.add(language.text("Your wallet balance is " + balance + ".", "Aapka wallet balance " + balance + " hai."));
        }
        if (snapshot.transactions() != null) {
            if (snapshot.transactions().isEmpty()) {
                parts.add(language.text("You have no recent transactions.", "Koi recent transaction nahi hai."));
            } else {
                parts.add(language.text("Recent transactions", "Haal ki transactions"));
                for (var payment : snapshot.transactions()) {
                    String direction = payment.direction().equals("OUTGOING")
                            ? language.text("Outgoing", "Bhejne ki payment") : language.text("Incoming", "Aane wali payment");
                    parts.add("%s INR %s (%s) — %s".formatted(direction, payment.amount().toPlainString(),
                            payment.category().toLowerCase(Locale.ROOT), payment.status()));
                }
            }
        }
        if (snapshot.disputes() != null) {
            int count = snapshot.disputes().size();
            long open = snapshot.disputes().stream().filter(ticket -> "OPEN".equals(ticket.status())).count();
            parts.add(language.text("You have %d disputes, %d open.".formatted(count, open),
                    "Aapke %d disputes hain, jinmein %d open hain.".formatted(count, open)));
            snapshot.disputes().stream().limit(3).forEach(ticket ->
                    parts.add(ticket.transactionId() + " — " + ticket.status()));
        }
        if (snapshot.risk() != null) {
            parts.add(language.text("Latest outgoing payment. ", "Aakhri outgoing payment. ")
                    + FraudExplainer.describe(snapshot.risk(), language));
        }
        if (!snapshot.unavailable().isEmpty()) {
            String missing = String.join(", ", snapshot.unavailable());
            parts.add(language.text("Live data unavailable for " + missing + ".",
                    "Abhi " + missing + " ka live data nahi mil raha hai."));
        }
        if (parts.isEmpty()) {
            parts.add(language.text("I can help with your wallet, recent payments, limits, refunds, MPIN, disputes, bill splits or AutoPay.",
                    "Wallet, recent payments, limits, refunds, MPIN, disputes, bill split ya AutoPay ke baare mein poochho."));
        }
        return new Reply(language, String.join("\n", parts), policy.sources(), snapshot);
    }
}
