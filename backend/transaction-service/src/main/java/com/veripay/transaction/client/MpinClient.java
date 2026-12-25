package com.veripay.transaction.client;

import com.veripay.payments.exception.ApiError;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class MpinClient {
    private final RestClient wallet;
    private final CircuitBreaker breaker = CircuitBreaker.of("wallet", CircuitBreakerConfig.custom()
            .minimumNumberOfCalls(5).slidingWindowSize(10).failureRateThreshold(50)
            .waitDurationInOpenState(Duration.ofSeconds(20))
            .ignoreExceptions(HttpClientErrorException.class).build());
    private final Retry retry = Retry.of("wallet", RetryConfig.custom().maxAttempts(2)
            .waitDuration(Duration.ofMillis(150))
            .retryExceptions(ResourceAccessException.class, HttpServerErrorException.class).build());

    public MpinClient(RestClient.Builder builder, @Value("${veripay.wallet-url}") String url) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(5));
        wallet = builder.baseUrl(url).requestFactory(factory).build();
    }

    public void verify(String bearer, String mpin) {
        try {
            breaker.executeRunnable(() -> retry.executeRunnable(() -> {
                var result = wallet.post().uri("/api/mpin/verify").headers(h -> h.setBearerAuth(bearer))
                        .body(Map.of("mpin", mpin)).retrieve().toBodilessEntity();
                if (result.getStatusCode() != HttpStatus.NO_CONTENT) {
                    throw new RestClientException("Unexpected MPIN response");
                }
            }));
        } catch (HttpClientErrorException error) {
            HttpStatus status = HttpStatus.resolve(error.getStatusCode().value());
            throw new ApiError(status == null ? HttpStatus.FORBIDDEN : status, "MPIN verification denied");
        } catch (RestClientException | CallNotPermittedException error) {
            throw new ApiError(HttpStatus.SERVICE_UNAVAILABLE, "Wallet verification unavailable. No payment made.");
        }
    }
}
