package com.veripay.ai;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.veripay.payments.ApiError;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
class LiveContext {
    record Activity(UUID transactionId, String direction, BigDecimal amount, String category,
                    String status, Instant createdAt) {}

    record Dispute(UUID transactionId, String status) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Snapshot(AccountClient.Wallet wallet, List<Activity> transactions, List<Dispute> disputes,
                    AccountClient.Assessment risk, List<String> unavailable) {}

    private static final Pattern BALANCE = Pattern.compile("\\b(balance|wallet|saldo|bache|bacha|remaining)\\b");
    private static final Pattern HISTORY = Pattern.compile("\\b(transactions?|payments?|activity|history|transfers?|kharcha|bheja|received|sent|debit|credit)\\b");
    private static final Pattern DISPUTES = Pattern.compile("\\b(disputes?|tickets?|complaints?|shikayat|chargeback|refunds?)\\b");
    private static final Pattern RISK = Pattern.compile("\\b(fraud|risk|blocked|flagged|allowed|suspicious|scam)\\b");
    private static final Pattern PERSONAL = Pattern.compile("\\b(my|i|me|last|recent|latest|show|status|open|pending|mera|meri|mere|maine|mujhe|dikhao|pichl[aei]|aakhri)\\b");
    private static final Pattern SUMMARY = Pattern.compile("\\b(summary|overview|account|saaransh)\\b");
    private final AccountClient client;

    LiveContext(AccountClient client) {
        this.client = client;
    }

    Snapshot gather(String message, Jwt jwt) {
        String question = LocalEmbedding.normalize(message);
        boolean all = SUMMARY.matcher(question).find();
        boolean personal = PERSONAL.matcher(question).find();
        boolean risk = all || RISK.matcher(question).find();
        boolean activity = all || HISTORY.matcher(question).find() || risk && personal;
        boolean tickets = all || DISPUTES.matcher(question).find() && personal;
        String token = jwt.getTokenValue();
        UUID user = UUID.fromString(jwt.getSubject());
        List<String> missing = new ArrayList<>();
        var wallet = all || BALANCE.matcher(question).find()
                ? load("wallet", missing, () -> client.wallet(token)) : null;
        List<Activity> recent = activity ? load("transactions", missing, () -> client.recent(token).stream()
                .filter(tx -> user.equals(tx.sender()) || user.equals(tx.recipient())).limit(3)
                .map(tx -> new Activity(tx.id(), user.equals(tx.sender()) ? "OUTGOING" : "INCOMING",
                        tx.amount(), tx.category(), tx.status(), tx.createdAt())).toList()) : null;
        List<Dispute> disputes = tickets ? load("disputes", missing, () -> client.tickets(token).stream()
                .filter(ticket -> user.equals(ticket.raisedBy()))
                .map(ticket -> new Dispute(ticket.transferId(), ticket.status())).toList()) : null;
        AccountClient.Assessment assessment = null;
        if (recent != null && risk) {
            assessment = recent.stream().filter(tx -> tx.direction().equals("OUTGOING")).findFirst()
                    .map(tx -> load("fraud", missing, () -> client.assessment(token, tx.transactionId())))
                    .orElse(null);
        }
        return new Snapshot(wallet, recent, disputes, assessment, List.copyOf(missing));
    }

    private <T> T load(String name, List<String> missing, Supplier<T> loader) {
        try {
            return loader.get();
        } catch (ApiError error) {
            if (error.status() != HttpStatus.SERVICE_UNAVAILABLE && error.status() != HttpStatus.NOT_FOUND) {
                throw error;
            }
            missing.add(name);
            return null;
        }
    }
}
