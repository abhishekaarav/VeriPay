package com.veripay.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.veripay.payments.ApiError;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
class AccountClient {
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Wallet(BigDecimal balance, String currency) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Transfer(UUID id, UUID sender, UUID recipient, BigDecimal amount, String category,
                    String status, Instant createdAt) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Ticket(UUID transferId, UUID raisedBy, String status) {}

    enum Decision { ALLOWED, FLAGGED, BLOCKED }

    record Assessment(UUID transactionId, Decision decision, int score, List<String> signals, String review) {}

    private final RestClient http;
    private final String walletUrl;
    private final String transactionUrl;
    private final String fraudUrl;
    private final CircuitBreaker wallet = breaker("wallet");
    private final CircuitBreaker payments = breaker("transactions");
    private final CircuitBreaker disputes = breaker("disputes");
    private final CircuitBreaker fraud = breaker("fraud");

    AccountClient(RestClient.Builder builder, @Value("${veripay.wallet-url}") String walletUrl,
                  @Value("${veripay.transaction-url}") String transactionUrl,
                  @Value("${veripay.fraud-url}") String fraudUrl) {
        this.walletUrl = walletUrl;
        this.transactionUrl = transactionUrl;
        this.fraudUrl = fraudUrl;
        var transport = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        var factory = new JdkClientHttpRequestFactory(transport);
        factory.setReadTimeout(Duration.ofSeconds(4));
        http = builder.requestFactory(factory).build();
    }

    Wallet wallet(String token) {
        return get(wallet, walletUrl + "/api/wallet", token, Wallet.class);
    }

    List<Transfer> recent(String token) {
        return List.of(get(payments, transactionUrl + "/api/transactions", token, Transfer[].class));
    }

    List<Ticket> tickets(String token) {
        return List.of(get(disputes, transactionUrl + "/api/disputes", token, Ticket[].class));
    }

    Assessment assessment(String token, UUID id) {
        var result = get(fraud, fraudUrl + "/api/internal/risk/" + id, token, Assessment.class);
        if (!id.equals(result.transactionId()) || result.decision() == null || result.signals() == null
                || result.score() < 0 || result.score() > 100) {
            throw unavailable();
        }
        return result;
    }

    private <T> T get(CircuitBreaker breaker, String url, String token, Class<T> type) {
        try {
            return breaker.executeSupplier(() -> {
                var response = http.get().uri(URI.create(url)).headers(headers -> headers.setBearerAuth(token))
                        .retrieve().toEntity(type);
                if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                    throw new RestClientException("Invalid context response");
                }
                return response.getBody();
            });
        } catch (HttpClientErrorException.NotFound error) {
            throw ApiError.missing();
        } catch (HttpClientErrorException.Unauthorized error) {
            throw new ApiError(HttpStatus.UNAUTHORIZED, "Please sign in again");
        } catch (HttpClientErrorException.Forbidden error) {
            throw new ApiError(HttpStatus.FORBIDDEN, "Access denied");
        } catch (CallNotPermittedException | RestClientException error) {
            throw unavailable();
        }
    }

    private static ApiError unavailable() {
        return new ApiError(HttpStatus.SERVICE_UNAVAILABLE, "Live information is temporarily unavailable");
    }

    private static CircuitBreaker breaker(String name) {
        return CircuitBreaker.of(name, CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.TIME_BASED)
                .slidingWindowSize(60).minimumNumberOfCalls(3).failureRateThreshold(50)
                .permittedNumberOfCallsInHalfOpenState(2)
                .waitDurationInOpenState(Duration.ofSeconds(20))
                .ignoreExceptions(HttpClientErrorException.class).build());
    }
}
