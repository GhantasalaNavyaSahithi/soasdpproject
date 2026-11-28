package com.warehouse.gateway.security;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import com.warehouse.gateway.filter.GatewayErrors;

import reactor.core.publisher.Mono;

/** Rejects tokens that were logged out. */
@Component
public class RevokedTokenFilter implements WebFilter {

    private final TokenBlacklist blacklist;

    public RevokedTokenFilter(TokenBlacklist blacklist) {
        this.blacklist = blacklist;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String header = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (header != null && header.startsWith("Bearer ")
                && blacklist.isRevoked(header.substring(7).trim())) {
            return GatewayErrors.write(exchange, HttpStatus.UNAUTHORIZED,
                    "Token has been logged out");
        }
        return chain.filter(exchange);
    }
}
