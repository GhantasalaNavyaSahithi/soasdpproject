package com.warehouse.gateway.filter;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;

import com.warehouse.gateway.util.JwtUtil;

import reactor.core.publisher.Mono;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class JwtAuthenticationFilter implements GlobalFilter {

    private final JwtUtil jwtUtil;

    public JwtAuthenticationFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain) {

        String path = exchange.getRequest()
                .getURI()
                .getPath();

        System.out.println(
                "===== JWT FILTER HIT: " + path
        );

        // ==========================================
        // ALLOW OPTIONS / CORS PREFLIGHT
        // ==========================================

        if (exchange.getRequest()
                .getMethod()
                .name()
                .equals("OPTIONS")) {

            return chain.filter(exchange);
        }

        // ==========================================
        // PUBLIC APIs
        // JWT NOT REQUIRED
        // ==========================================

        if (path.startsWith(
                "/auth-service/api/auth/login")

                || path.startsWith(
                "/auth-service/api/auth/register")

                || path.startsWith(
                "/product-service/api/products")

                || path.startsWith(
                "/warehouse-service/api/warehouses")) {

            System.out.println(
                    "===== PUBLIC API - JWT NOT REQUIRED"
            );

            return chain.filter(exchange);
        }

        // ==========================================
        // PROTECTED APIs
        // Inventory and Orders come here
        // ==========================================

        String authHeader =
                exchange.getRequest()
                        .getHeaders()
                        .getFirst(
                                HttpHeaders.AUTHORIZATION
                        );

        // ==========================================
        // CHECK AUTHORIZATION HEADER
        // ==========================================

        if (authHeader == null
                || !authHeader.startsWith("Bearer ")) {

            System.out.println(
                    "===== JWT FILTER: Missing token"
            );

            exchange.getResponse()
                    .setStatusCode(
                            HttpStatus.UNAUTHORIZED
                    );

            return exchange.getResponse()
                    .setComplete();
        }

        // ==========================================
        // EXTRACT TOKEN
        // ==========================================

        String token =
                authHeader.substring(7);

        // ==========================================
        // VALIDATE TOKEN
        // ==========================================

        if (!jwtUtil.validateToken(token)) {

            System.out.println(
                    "===== JWT FILTER: Invalid token"
            );

            exchange.getResponse()
                    .setStatusCode(
                            HttpStatus.UNAUTHORIZED
                    );

            return exchange.getResponse()
                    .setComplete();
        }

        // ==========================================
        // VALID TOKEN
        // ==========================================

        System.out.println(
                "===== JWT FILTER: Valid token"
        );

        return chain.filter(exchange);
    }
}