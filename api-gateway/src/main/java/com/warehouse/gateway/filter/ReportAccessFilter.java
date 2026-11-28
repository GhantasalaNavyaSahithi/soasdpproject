package com.warehouse.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

/**
 * Reports are for ADMIN and MANAGER only. Runs after JwtAuthenticationFilter,
 * which sets X-Auth-Role from the verified token.
 */
@Component
public class ReportAccessFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        if (!path.startsWith("/report-service/")
                || HttpMethod.OPTIONS.equals(exchange.getRequest().getMethod())
                || path.startsWith("/report-service/actuator")) {
            return chain.filter(exchange);
        }
        String role = exchange.getRequest().getHeaders().getFirst("X-Auth-Role");
        if ("ADMIN".equals(role) || "MANAGER".equals(role)) {
            return chain.filter(exchange);
        }
        return GatewayErrors.write(exchange, HttpStatus.FORBIDDEN,
                "Reports are available to ADMIN and MANAGER only");
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
