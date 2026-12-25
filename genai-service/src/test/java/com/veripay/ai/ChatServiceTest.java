package com.veripay.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sun.net.httpserver.HttpServer;
import com.veripay.payments.ApiError;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.client.RestClient;

class ChatServiceTest {
    private final UUID user = UUID.randomUUID();
    private final String token = "user-access";
    private final Jwt jwt = Jwt.withTokenValue(token).header("alg", "HS256").subject(user.toString()).build();
    private final AccountClient client = mock(AccountClient.class);
    private final PolicyService policies = mock(PolicyService.class);

    @Test
    void combinesPolicyAndCallerScopedLiveDataInHinglish() {
        var id = UUID.randomUUID();
        var other = UUID.randomUUID();
        String prompt = "Mera account summary aur daily limit kya hai?";
        when(policies.answer(prompt, Language.HINGLISH))
                .thenReturn(new PolicyService.Answer("Daily limit INR 5000 hai.", List.of()));
        when(client.wallet(token)).thenReturn(new AccountClient.Wallet(new BigDecimal("800.25"), "INR"));
        when(client.recent(token)).thenReturn(List.of(
                new AccountClient.Transfer(other, other, UUID.randomUUID(), BigDecimal.TEN, "BILLS", "FAILED", Instant.now()),
                new AccountClient.Transfer(id, user, other, BigDecimal.ONE, "FOOD", "FLAGGED", Instant.now())));
        when(client.tickets(token)).thenReturn(List.of(new AccountClient.Ticket(id, user, "OPEN"),
                new AccountClient.Ticket(other, other, "REJECTED")));
        when(client.assessment(token, id)).thenReturn(new AccountClient.Assessment(id,
                AccountClient.Decision.FLAGGED, 40, List.of("AMOUNT_ANOMALY"), null));

        var reply = new ChatService(policies, new LiveContext(client)).respond(prompt, null, jwt);

        assertThat(reply.language()).isEqualTo(Language.HINGLISH);
        assertThat(reply.answer()).contains("Daily limit INR 5000", "800.25", "food", "OPEN", "40/100", "average")
                .doesNotContain("FAILED", "REJECTED", other.toString(), token);
        assertThat(reply.context().transactions()).hasSize(1);
        assertThat(reply.context().disputes()).hasSize(1);
        assertThat(reply.context().unavailable()).isEmpty();
    }

    @Test
    void opensCircuitAndStillReturnsPolicyWithoutInventingABalance() throws Exception {
        var attempts = new AtomicInteger();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/wallet", exchange -> {
            if (("Bearer " + token).equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
                attempts.incrementAndGet();
            }
            exchange.sendResponseHeaders(503, -1);
            exchange.close();
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort();
            var context = new LiveContext(new AccountClient(RestClient.builder(), url, url, url));
            var service = new ChatService(policies, context);
            String message = "What is my wallet balance and daily limit?";
            when(policies.answer(message, Language.ENGLISH))
                    .thenReturn(new PolicyService.Answer("Daily limit INR 5000.", List.of()));
            for (int i = 0; i < 4; i++) {
                var reply = service.respond(message, Language.ENGLISH, jwt);
                assertThat(reply.answer()).contains("Daily limit INR 5000.", "unavailable for wallet");
                assertThat(reply.context().wallet()).isNull();
                assertThat(reply.context().unavailable()).containsExactly("wallet");
            }
            assertThat(attempts.get()).isEqualTo(3);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void historyAndDisputesRecoverTogetherWhenCoreStartsAfterChat() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var requests = new AtomicInteger();
        server.createContext("/api/", exchange -> {
            if (requests.incrementAndGet() <= 2) {
                exchange.sendResponseHeaders(503, -1);
            } else {
                byte[] response = "[]".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);
            }
            exchange.close();
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort();
            var context = new LiveContext(new AccountClient(RestClient.builder(), url, url, url));
            String message = "Show my transactions and disputes";
            assertThat(context.gather(message, jwt).unavailable()).containsExactly("transactions", "disputes");
            var recovered = context.gather(message, jwt);
            assertThat(recovered.unavailable()).isEmpty();
            assertThat(recovered.transactions()).isEmpty();
            assertThat(recovered.disputes()).isEmpty();
            assertThat(requests.get()).isEqualTo(4);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void neverTreatsAccessDenialAsAnOutage() {
        var denial = new ApiError(HttpStatus.FORBIDDEN, "Access denied");
        when(client.wallet(token)).thenThrow(denial);
        assertThatThrownBy(() -> new LiveContext(client).gather("wallet balance", jwt)).isSameAs(denial);
    }
}
