package com.veripay.fraud.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sun.net.httpserver.HttpServer;
import com.veripay.fraud.client.MlClient;
import com.veripay.fraud.dto.MlScore;
import com.veripay.fraud.model.Decision;
import com.veripay.payments.model.Event;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class HybridRiskEngineTest {
    private final RiskEngine rules = new RiskEngine();
    private final ZoneId zone = ZoneId.of("Asia/Kolkata");
    private final Event event = new Event(UUID.randomUUID(), Event.Kind.PAYMENT_PENDING, UUID.randomUUID(),
            UUID.randomUUID(), UUID.randomUUID(), new BigDecimal("100.00"), "device-id", "city",
            Instant.parse("2026-01-01T12:00:00Z"));

    @Test
    void neverReducesAHighRuleScore() {
        var client = mock(MlClient.class);
        when(client.score(any())).thenReturn(Optional.of(new MlScore(10, false, List.of())));
        var result = new HybridRiskEngine(rules, client, zone).score(event, 8, null);
        assertThat(result.decision()).isEqualTo(Decision.BLOCKED);
        assertThat(result.score()).isEqualTo(80);
        assertThat(result.mlScore()).isEqualTo(10);
    }

    @Test
    void sendsOnlyFeaturesAndOpensCircuitAfterFailures() throws Exception {
        var requests = new AtomicInteger();
        var sent = new AtomicReference<String>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/ml/score", exchange -> {
            sent.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            int call = requests.incrementAndGet();
            if (call <= 2) {
                String body = call == 1 ? """
                        {"ml_risk_score":96,"anomaly_flag":true,"top_contributing_features":["amount"]}
                        """ : "{}";
                byte[] data = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, data.length);
                exchange.getResponseBody().write(data);
            } else {
                exchange.sendResponseHeaders(503, -1);
            }
            exchange.close();
        });
        server.start();
        try {
            var client = new MlClient(RestClient.builder(), "http://127.0.0.1:" + server.getAddress().getPort());
            var engine = new HybridRiskEngine(rules, client, zone);
            var result = engine.score(event, 1, null);
            assertThat(result.score()).isEqualTo(48);
            assertThat(result.decision()).isEqualTo(Decision.FLAGGED);
            assertThat(result.reasons()).containsExactly("ML_ANOMALY");
            assertThat(sent.get()).contains("\"hour_of_day\":17", "\"amount_ratio_vs_avg\":1",
                    "\"is_new_device\":false", "\"is_location_jump\":false", "\"tx_count_last_min\":1")
                    .doesNotContain(event.senderId().toString(), "device-id", "city");
            for (int i = 0; i < 4; i++) {
                assertThat(engine.score(event, 1, null)).isEqualTo(rules.score(event, 1, null));
            }
            assertThat(requests.get()).isEqualTo(3);
        } finally {
            server.stop(0);
        }
    }
}
