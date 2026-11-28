package com.warehouse.gateway.filter;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import reactor.core.publisher.Mono;

/** Tags every request with X-Correlation-Id and logs method, path, status and time. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter implements WebFilter {

    public static final String HEADER = "X-Correlation-Id";

    private static final Logger log = LoggerFactory.getLogger(CorrelationIdFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String given = exchange.getRequest().getHeaders().getFirst(HEADER);
        String id = given != null && given.matches("[A-Za-z0-9-]{1,64}")
                ? given : UUID.randomUUID().toString();

        ServerWebExchange mutated = exchange.mutate()
                .request(exchange.getRequest().mutate().headers(h -> h.set(HEADER, id)).build())
                .build();
        mutated.getResponse().getHeaders().set(HEADER, id);

        long start = System.currentTimeMillis();
        return chain.filter(mutated).doFinally(signal -> log.info("[{}] {} {} -> {} ({} ms)",
                id,
                exchange.getRequest().getMethod(),
                exchange.getRequest().getURI().getPath(),
                mutated.getResponse().getStatusCode(),
                System.currentTimeMillis() - start));
    }
}
