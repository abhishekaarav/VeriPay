package com.veripay.gateway.config;

import java.net.InetSocketAddress;
import java.util.Optional;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class IdentityFilter implements GlobalFilter, Ordered {
    @Override
    public int getOrder() {
        return -100;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return exchange.getPrincipal()
                .ofType(JwtAuthenticationToken.class)
                .map(auth -> Optional.of(auth.getToken()))
                .defaultIfEmpty(Optional.empty())
                .flatMap(token -> {
                    var request = exchange.getRequest().mutate().headers(headers -> {
                        headers.remove("X-User-Id");
                        headers.remove("X-User-Role");
                        token.ifPresent(jwt -> {
                            headers.set("X-User-Id", jwt.getSubject());
                            headers.set("X-User-Role", jwt.getClaimAsString("role"));
                        });
                    }).build();
                    return chain.filter(exchange.mutate().request(request).build());
                });
    }

    @Bean
    KeyResolver clientKeyResolver() {
        return exchange -> exchange.getPrincipal()
                .ofType(JwtAuthenticationToken.class)
                .map(auth -> "user:" + auth.getToken().getSubject())
                .switchIfEmpty(Mono.fromSupplier(() -> {
                    InetSocketAddress address = exchange.getRequest().getRemoteAddress();
                    return "ip:" + (address == null ? "unknown" : address.getHostString());
                }));
    }
}
