package com.veripay.ai;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

class PolicyWriterTest {
    private final List<PolicyIndex.Source> sources = List.of(new PolicyIndex.Source("refunds", "Policy facts", 0.9));

    @ParameterizedTest
    @EnumSource(value = LlmOptions.Provider.class, names = {"OLLAMA", "OPENAI_COMPATIBLE"})
    void supportsBothOptionalHttpFormatsAndFallsBackOnError(LlmOptions.Provider provider) throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        boolean ollama = provider == LlmOptions.Provider.OLLAMA;
        String path = ollama ? "/api/chat" : "/v1/chat/completions";
        var sent = new AtomicReference<String>();
        server.createContext(path, exchange -> {
            sent.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String message = "{\"message\":{\"content\":\"Summary\"}}";
            byte[] response = (ollama ? message : "{\"choices\":[" + message + "]}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        String url = "http://127.0.0.1:" + server.getAddress().getPort();
        var options = new LlmOptions(provider, "mock", url, "", url + "/v1", "");
        var writer = new PolicyWriter(options, RestClient.builder());
        server.start();
        try {
            assertThat(writer.write(sources, Language.ENGLISH)).isEqualTo("Summary");
            assertThat(sent.get()).contains("Policy facts", "mock").doesNotContain("Bearer", "wallet", "transactionId");
        } finally {
            server.stop(0);
        }
        assertThat(writer.write(sources, Language.ENGLISH)).isEqualTo("Policy facts");
    }

    @Test
    void localProviderPreservesTheRetrievedFacts() {
        var options = new LlmOptions(LlmOptions.Provider.LOCAL, "", "", "", "", "");
        assertThat(new PolicyWriter(options, RestClient.builder()).write(sources, Language.HINGLISH))
                .isEqualTo("Policy facts");
    }
}
