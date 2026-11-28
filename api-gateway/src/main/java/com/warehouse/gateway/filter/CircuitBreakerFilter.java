package com.warehouse.gateway.filter;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import com.warehouse.gateway.resilience.SimpleCircuitBreaker;

import reactor.core.publisher.Mono;

/**
 * One circuit breaker per downstream service. When a service keeps failing the
 * gateway returns a 503 fallback immediately instead of waiting for it.
 */
@Component
public class CircuitBreakerFilter implements GlobalFilter, Ordered {

    private final Map<String, SimpleCircuitBreaker> breakers = new ConcurrentHashMap<>();

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String[] parts = exchange.getRequest().getURI().getPath().split("/");
        String service = parts.length > 1 ? parts[1] : "";
        if (!service.endsWith("-service")) {
            return chain.filter(exchange);
        }
        SimpleCircuitBreaker breaker = breakers.computeIfAbsent(
                service, s -> new SimpleCircuitBreaker(5, 10_000));

        if (!breaker.allowRequest()) {
            return fallback(exchange, service);
        }
        return chain.filter(exchange)
                .then(Mono.fromRunnable(() -> {
                    var status = exchange.getResponse().getStatusCode();
                    if (status != null && (status.value() == 502 || status.value() == 504)) {
                        breaker.recordFailure();
                    } else {
                        breaker.recordSuccess();
                    }
                }).then())
                .onErrorResume(error -> {
                    breaker.recordFailure();
                    return exchange.getResponse().isCommitted()
                            ? Mono.error(error)
                            : fallback(exchange, service);
                });
    }

    private Mono<Void> fallback(ServerWebExchange exchange, String service) {
        return GatewayErrors.write(exchange, HttpStatus.SERVICE_UNAVAILABLE,
                service.replaceAll("[^a-z-]", "") + " is currently unavailable. Please try again later");
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 20;
    }
}
