package com.veripay.gateway.config;

import java.net.InetSocketAddress;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

class IdentityFilterTest {
    private final IdentityFilter filter = new IdentityFilter();

    @Test
    void stripsUntrustedHeadersAndUsesSocketIpForPublicRequests() {
        var exchange = request();
        StepVerifier.create(filter.filter(exchange, forwarded -> {
            var headers = forwarded.getRequest().getHeaders();
            assertThat(headers.containsKey("X-User-Id")).isFalse();
            assertThat(headers.containsKey("X-User-Role")).isFalse();
            return Mono.empty();
        })).verifyComplete();
        StepVerifier.create(filter.clientKeyResolver().resolve(exchange)).expectNext("ip:127.0.0.1").verifyComplete();
    }

    @Test
    void authenticatedIdentityOverridesAllSpoofedValues() {
        String id = UUID.randomUUID().toString();
        var jwt = Jwt.withTokenValue("test").header("alg", "HS256").subject(id).claim("role", "ROLE_USER").build();
        var exchange = request().mutate().principal(Mono.just(new JwtAuthenticationToken(jwt))).build();
        StepVerifier.create(filter.filter(exchange, forwarded -> {
            var headers = forwarded.getRequest().getHeaders();
            assertThat(headers.get("X-User-Id")).containsExactly(id);
            assertThat(headers.get("X-User-Role")).containsExactly("ROLE_USER");
            return Mono.empty();
        })).verifyComplete();
        StepVerifier.create(filter.clientKeyResolver().resolve(exchange)).expectNext("user:" + id).verifyComplete();
    }

    private ServerWebExchange request() {
        return MockServerWebExchange.from(MockServerHttpRequest.get("/api/wallet")
                .remoteAddress(new InetSocketAddress("127.0.0.1", 10001))
                .header("X-Forwarded-For", "203.0.113.1")
                .header("x-user-id", "fake")
                .header("X-User-Role", "ROLE_ADMIN").build());
    }
}
