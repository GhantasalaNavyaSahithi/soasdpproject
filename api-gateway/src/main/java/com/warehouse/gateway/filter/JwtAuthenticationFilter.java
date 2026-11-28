package com.warehouse.gateway.filter;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import com.warehouse.gateway.util.JwtUtil;

import io.jsonwebtoken.Claims;
import reactor.core.publisher.Mono;

/**
 * Central security point:
 *  1. login / register are public
 *  2. every other request needs a valid Bearer JWT      -> else 401
 *  3. role rules are applied (ADMIN / MANAGER / USER)   -> else 403
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class JwtAuthenticationFilter implements GlobalFilter {

    private static final String LOGIN_PATH = "/auth-service/api/auth/login";
    private static final String REGISTER_PATH = "/auth-service/api/auth/register";
    private static final String USERS_PATH = "/auth-service/api/auth/users";

    private static final Set<String> WRITE_METHODS =
            Set.of("POST", "PUT", "PATCH", "DELETE");

    private final JwtUtil jwtUtil;

    public JwtAuthenticationFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange,
                             GatewayFilterChain chain) {

        ServerHttpRequest request = exchange.getRequest();
        String path = normalize(request.getURI().getPath());
        String method = request.getMethod().name();

        // CORS pre-flight and public endpoints
        if ("OPTIONS".equals(method) || isPublic(method, path)) {
            return chain.filter(exchange);
        }

        String authHeader = request.getHeaders().getFirst("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return reject(exchange, HttpStatus.UNAUTHORIZED,
                    "Missing or invalid Authorization header");
        }

        Optional<Claims> claims =
                jwtUtil.parseToken(authHeader.substring(7).trim());

        if (claims.isEmpty()) {
            return reject(exchange, HttpStatus.UNAUTHORIZED,
                    "Invalid or expired token");
        }

        String role = claims.get().get("role", String.class);
        role = role == null ? "USER" : role.trim().toUpperCase(Locale.ROOT);

        if (!isAuthorized(method, path, role)) {
            return reject(exchange, HttpStatus.FORBIDDEN,
                    "You do not have permission to perform this action");
        }

        // Forward trusted identity to downstream services
        // (client-supplied copies of these headers are overwritten).
        String username = claims.get().getSubject();
        String finalRole = role;

        ServerHttpRequest mutated = request.mutate()
                .headers(h -> {
                    h.set("X-Auth-User", username);
                    h.set("X-Auth-Role", finalRole);
                })
                .build();

        return chain.filter(exchange.mutate().request(mutated).build());
    }

    // -----------------------------------------------------------------
    // RULES (package-private + static so they are easy to unit test)
    // -----------------------------------------------------------------

    static boolean isPublic(String method, String path) {
        if (path.startsWith("/actuator")) {
            return true;
        }
        return "POST".equals(method)
                && (LOGIN_PATH.equals(path) || REGISTER_PATH.equals(path));
    }

    static boolean isAuthorized(String method, String path, String role) {
        boolean privileged = "ADMIN".equals(role) || "MANAGER".equals(role);

        // user list: administrators only
        if (path.startsWith(USERS_PATH)) {
            return "ADMIN".equals(role);
        }

        // changing master data: admin / manager
        boolean masterData = path.startsWith("/product-service/")
                || path.startsWith("/warehouse-service/")
                || path.startsWith("/inventory-service/");

        if (masterData && WRITE_METHODS.contains(method)) {
            return privileged;
        }

        // deleting orders: admin / manager
        if (path.startsWith("/order-service/") && "DELETE".equals(method)) {
            return privileged;
        }

        return true;
    }

    private static String normalize(String path) {
        if (path.length() > 1 && path.endsWith("/")) {
            return path.substring(0, path.length() - 1);
        }
        return path;
    }

    private Mono<Void> reject(ServerWebExchange exchange,
                              HttpStatus status, String message) {

        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String body = "{\"timestamp\":\"" + Instant.now()
                + "\",\"status\":" + status.value()
                + ",\"error\":\"" + status.getReasonPhrase()
                + "\",\"message\":\"" + message + "\"}";

        DataBuffer buffer = response.bufferFactory()
                .wrap(body.getBytes(StandardCharsets.UTF_8));

        return response.writeWith(Mono.just(buffer));
    }
}
