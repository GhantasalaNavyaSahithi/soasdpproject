package com.warehouse.gateway.filter;

import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

/** Fixed-window rate limit per client IP; answers 429 when exceeded. */
@Component
public class RateLimitFilter implements GlobalFilter, Ordered {

    private final int limit;
    private final long windowMillis;
    private final Map<String, long[]> windows = new ConcurrentHashMap<>();

    public RateLimitFilter(
            @Value("${gateway.rate-limit.requests:100}") int limit,
            @Value("${gateway.rate-limit.window-ms:10000}") long windowMillis) {
        this.limit = limit;
        this.windowMillis = windowMillis;
    }

    boolean tryAcquire(String client, long now) {
        long[] window = windows.compute(client, (k, v) -> {
            if (v == null || now - v[0] >= windowMillis) {
                return new long[] { now, 1 };
            }
            return new long[] { v[0], v[1] + 1 };
        });
        return window[1] <= limit;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        InetSocketAddress address = exchange.getRequest().getRemoteAddress();
        String client = address == null ? "unknown" : address.getHostString();

        if (!tryAcquire(client, System.currentTimeMillis())) {
            return GatewayErrors.write(exchange, HttpStatus.TOO_MANY_REQUESTS,
                    "Too many requests. Please try again shortly");
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 5;
    }
}
