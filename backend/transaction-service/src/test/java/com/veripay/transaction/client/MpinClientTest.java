package com.veripay.transaction.client;

import com.sun.net.httpserver.HttpServer;
import com.veripay.payments.exception.ApiError;
import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MpinClientTest {
    private HttpServer server;
    private MpinClient client;
    private final AtomicInteger calls = new AtomicInteger();
    private int status;

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/mpin/verify", exchange -> {
            calls.incrementAndGet();
            exchange.getRequestBody().readAllBytes();
            exchange.sendResponseHeaders(status, -1);
            exchange.close();
        });
        server.start();
        client = new MpinClient(RestClient.builder(), "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void retriesTransientFailuresThenOpensAndFailsClosed() {
        status = 503;
        for (int i = 0; i < 6; i++) {
            assertThatThrownBy(() -> client.verify("token", "0007")).isInstanceOfSatisfying(ApiError.class,
                    ex -> assertThat(ex.status()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
        }
        assertThat(calls).hasValue(10);
    }

    @Test
    void invalidPinIsNeverRetried() {
        status = 403;
        assertThatThrownBy(() -> client.verify("token", "0007")).isInstanceOfSatisfying(ApiError.class,
                ex -> assertThat(ex.status()).isEqualTo(HttpStatus.FORBIDDEN));
        assertThat(calls).hasValue(1);
    }
}
