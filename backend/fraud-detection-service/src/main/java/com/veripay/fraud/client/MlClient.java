package com.veripay.fraud.client;

import com.veripay.fraud.dto.MlFeatures;
import com.veripay.fraud.dto.MlScore;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class MlClient {
    private final RestClient client;
    private final CircuitBreaker breaker = CircuitBreaker.of("fraud-ml", CircuitBreakerConfig.custom()
            .slidingWindowSize(8).minimumNumberOfCalls(3).failureRateThreshold(50)
            .waitDurationInOpenState(Duration.ofSeconds(20)).permittedNumberOfCallsInHalfOpenState(2).build());

    public MlClient(RestClient.Builder builder, @Value("${veripay.ml-url}") String url) {
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        var transport = new JdkClientHttpRequestFactory(http);
        transport.setReadTimeout(Duration.ofSeconds(2));
        client = builder.baseUrl(url).requestFactory(transport).build();
    }

    public Optional<MlScore> score(MlFeatures features) {
        try {
            return Optional.of(breaker.executeSupplier(() -> {
                var result = client.post().uri("/api/v1/ml/score").body(features).retrieve().body(MlScore.class);
                if (result == null) {
                    throw new RestClientException("ML returned no score");
                }
                return result;
            }));
        } catch (CallNotPermittedException | RestClientException unavailable) {
            return Optional.empty();
        }
    }
}
