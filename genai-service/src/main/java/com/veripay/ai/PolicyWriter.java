package com.veripay.ai;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
class PolicyWriter {
    private static final Logger LOG = LoggerFactory.getLogger(PolicyWriter.class);
    private final LlmOptions options;
    private final RestClient client;
    private final CircuitBreaker breaker = CircuitBreaker.ofDefaults("policy-writer");

    PolicyWriter(LlmOptions options, RestClient.Builder builder) {
        this.options = options;
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(8));
        client = builder.requestFactory(factory).build();
    }

    String write(List<PolicyIndex.Source> sources, Language language) {
        String facts = sources.stream().map(PolicyIndex.Source::snippet).collect(Collectors.joining("\n"));
        if (options.provider() == LlmOptions.Provider.LOCAL || facts.isBlank()) {
            return facts;
        }
        try {
            return breaker.executeSupplier(() -> summarize(facts, language));
        } catch (RuntimeException error) {
            LOG.warn("Optional policy writer unavailable. Using local policy text.");
            return facts;
        }
    }

    private String summarize(String facts, Language language) {
        boolean ollama = options.provider() == LlmOptions.Provider.OLLAMA;
        String base = ollama ? options.ollamaUrl() : options.baseUrl();
        String key = ollama ? options.ollamaKey() : options.apiKey();
        URI endpoint = URI.create(base.replaceAll("/+$", "") + (ollama ? "/api/chat" : "/chat/completions"));
        String instructions = "Summarize these VeriPay policies in " + language.text("English", "Roman-script Hinglish")
                + ". Use only the supplied facts. Keep exact amounts, deadlines and restrictions."
                + " Do not request credentials or suggest links.";
        var messages = List.of(Map.of("role", "system", "content", instructions),
                Map.of("role", "user", "content", facts));
        var response = client.post().uri(endpoint).headers(headers -> {
            if (key != null && !key.isBlank()) {
                headers.setBearerAuth(key);
            }
        }).body(Map.of("model", options.model(), "messages", messages, "stream", false))
                .retrieve().body(JsonNode.class);
        String result = response == null ? "" : response.at(ollama ? "/message/content"
                : "/choices/0/message/content").asText("").strip();
        if (result.isEmpty() || result.length() > 2500) {
            throw new IllegalStateException("Unusable policy summary");
        }
        return result;
    }
}
