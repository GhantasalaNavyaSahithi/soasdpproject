package com.warehouse.gateway.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;

import com.warehouse.gateway.util.JwtUtil;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import reactor.core.publisher.Mono;

class JwtAuthenticationFilterTest {

    private static final String SECRET =
            "MyVerySecretKeyForWarehouseManagementSystem2026";

    private JwtAuthenticationFilter filter;
    private AtomicReference<ServerWebExchange> forwarded;
    private GatewayFilterChain chain;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter(new JwtUtil(SECRET));
        forwarded = new AtomicReference<>();
        chain = ex -> {
            forwarded.set(ex);
            return Mono.empty();
        };
    }

    private String token(String role, long ttlMs, String secret) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject("tester")
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + ttlMs))
                .signWith(key)
                .compact();
    }

    private MockServerWebExchange call(HttpMethod method, String path,
                                       String bearer) {
        MockServerHttpRequest.BaseBuilder<?> builder =
                MockServerHttpRequest.method(method, path);
        if (bearer != null) {
            builder.header("Authorization", "Bearer " + bearer);
        }
        MockServerWebExchange exchange =
                MockServerWebExchange.from(builder.build());
        filter.filter(exchange, chain).block();
        return exchange;
    }

    // ---------- public endpoints ----------

    @Test
    void login_isPublic() {
        call(HttpMethod.POST, "/auth-service/api/auth/login", null);
        assertNotNull(forwarded.get());
    }

    @Test
    void register_isPublic() {
        call(HttpMethod.POST, "/auth-service/api/auth/register", null);
        assertNotNull(forwarded.get());
    }

    @Test
    void preflightOptions_isPublic() {
        call(HttpMethod.OPTIONS, "/product-service/api/products", null);
        assertNotNull(forwarded.get());
    }

    // ---------- 401 cases ----------

    @Test
    void noToken_returns401JsonBody() {
        MockServerWebExchange ex =
                call(HttpMethod.GET, "/product-service/api/products", null);

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getResponse().getStatusCode());
        assertTrue(ex.getResponse().getBodyAsString().block()
                .contains("\"status\":401"));
        assertEquals(null, forwarded.get());
    }

    @Test
    void invalidToken_returns401() {
        MockServerWebExchange ex = call(HttpMethod.GET,
                "/product-service/api/products", "garbage");
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getResponse().getStatusCode());
    }

    @Test
    void expiredToken_returns401() {
        MockServerWebExchange ex = call(HttpMethod.GET,
                "/product-service/api/products", token("ADMIN", -5000, SECRET));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getResponse().getStatusCode());
    }

    @Test
    void tokenSignedWithWrongKey_returns401() {
        String bad = token("ADMIN", 60_000,
                "AnotherCompletelyDifferentSecretKey1234567890");
        MockServerWebExchange ex = call(HttpMethod.GET,
                "/product-service/api/products", bad);
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getResponse().getStatusCode());
    }

    @Test
    void registerWithGetMethod_isNotPublic() {
        MockServerWebExchange ex = call(HttpMethod.GET,
                "/auth-service/api/auth/register", null);
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getResponse().getStatusCode());
    }

    // ---------- authenticated access + role rules ----------

    @Test
    void validToken_forwardsRequestWithIdentityHeaders() {
        call(HttpMethod.GET, "/product-service/api/products",
                token("USER", 60_000, SECRET));

        assertNotNull(forwarded.get());
        assertEquals("tester",
                forwarded.get().getRequest().getHeaders().getFirst("X-Auth-User"));
        assertEquals("USER",
                forwarded.get().getRequest().getHeaders().getFirst("X-Auth-Role"));
    }

    @Test
    void user_canCreateOrders() {
        call(HttpMethod.POST, "/order-service/api/orders",
                token("USER", 60_000, SECRET));
        assertNotNull(forwarded.get());
    }

    @Test
    void user_cannotCreateProducts_returns403() {
        MockServerWebExchange ex = call(HttpMethod.POST,
                "/product-service/api/products", token("USER", 60_000, SECRET));

        assertEquals(HttpStatus.FORBIDDEN, ex.getResponse().getStatusCode());
        assertEquals(null, forwarded.get());
    }

    @Test
    void user_cannotDeleteWarehouse_returns403() {
        MockServerWebExchange ex = call(HttpMethod.DELETE,
                "/warehouse-service/api/warehouses/1",
                token("USER", 60_000, SECRET));
        assertEquals(HttpStatus.FORBIDDEN, ex.getResponse().getStatusCode());
    }

    @Test
    void user_cannotDeleteOrders_returns403() {
        MockServerWebExchange ex = call(HttpMethod.DELETE,
                "/order-service/api/orders/1", token("USER", 60_000, SECRET));
        assertEquals(HttpStatus.FORBIDDEN, ex.getResponse().getStatusCode());
    }

    @Test
    void user_cannotModifyInventory_returns403() {
        MockServerWebExchange ex = call(HttpMethod.PUT,
                "/inventory-service/api/inventory/decrease",
                token("USER", 60_000, SECRET));
        assertEquals(HttpStatus.FORBIDDEN, ex.getResponse().getStatusCode());
    }

    @Test
    void manager_canCreateProducts() {
        call(HttpMethod.POST, "/product-service/api/products",
                token("MANAGER", 60_000, SECRET));
        assertNotNull(forwarded.get());
    }

    @Test
    void manager_cannotListUsers_returns403() {
        MockServerWebExchange ex = call(HttpMethod.GET,
                "/auth-service/api/auth/users", token("MANAGER", 60_000, SECRET));
        assertEquals(HttpStatus.FORBIDDEN, ex.getResponse().getStatusCode());
    }

    @Test
    void admin_canListUsers() {
        call(HttpMethod.GET, "/auth-service/api/auth/users",
                token("ADMIN", 60_000, SECRET));
        assertNotNull(forwarded.get());
    }

    @Test
    void roleComparison_isCaseInsensitive() {
        call(HttpMethod.DELETE, "/product-service/api/products/1",
                token("admin", 60_000, SECRET));
        assertNotNull(forwarded.get());
    }

    @Test
    void spoofedIdentityHeaders_areOverwritten() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/product-service/api/products")
                .header("Authorization", "Bearer " + token("USER", 60_000, SECRET))
                .header("X-Auth-Role", "ADMIN")
                .build();
        filter.filter(MockServerWebExchange.from(request), chain).block();

        assertEquals("USER",
                forwarded.get().getRequest().getHeaders().getFirst("X-Auth-Role"));
    }

    // ---------- rule helpers ----------

    @Test
    void isAuthorized_readsAreOpenToEveryRole() {
        assertTrue(JwtAuthenticationFilter.isAuthorized(
                "GET", "/inventory-service/api/inventory", "USER"));
        assertFalse(JwtAuthenticationFilter.isAuthorized(
                "POST", "/inventory-service/api/inventory", "USER"));
    }
}
