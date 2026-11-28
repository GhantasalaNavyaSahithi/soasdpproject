package com.warehouse.gateway.filter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

/** Adds the internal key to forwarded requests, replacing any client-supplied value. */
@Component
public class InternalKeyFilter implements GlobalFilter, Ordered {

    private final String key;

    public InternalKeyFilter(
            @Value("${internal.api-key:warehouse-internal-key-change-me}") String key) {
        this.key = key;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return chain.filter(exchange.mutate()
                .request(exchange.getRequest().mutate()
                        .headers(h -> h.set("X-Internal-Key", key))
                        .build())
                .build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 15;
    }
}
