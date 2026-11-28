package com.warehouse.gateway.filter;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

class GatewayAdditionsTest {

    private final AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
    private final GatewayFilterChain chain = exchange -> {
        forwarded.set(exchange);
        return Mono.empty();
    };

    private MockServerWebExchange exchange(String path, String role) {
        return MockServerWebExchange.from(
                MockServerHttpRequest.get(path).header("X-Auth-Role", role).build());
    }

    @Test
    void rateLimit_blocksAfterLimitAndResetsInNextWindow() {
        RateLimitFilter filter = new RateLimitFilter(2, 1000);

        assertThat(filter.tryAcquire("a", 0)).isTrue();
        assertThat(filter.tryAcquire("a", 1)).isTrue();
        assertThat(filter.tryAcquire("a", 2)).isFalse();
        assertThat(filter.tryAcquire("b", 2)).isTrue();
        assertThat(filter.tryAcquire("a", 1000)).isTrue();
    }

    @Test
    void reports_areForbiddenForNormalUsers() {
        MockServerWebExchange ex = exchange("/report-service/api/reports/summary", "USER");
        new ReportAccessFilter().filter(ex, chain).block();

        assertThat(ex.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(forwarded.get()).isNull();
    }

    @Test
    void reports_areAllowedForManagers() {
        new ReportAccessFilter()
                .filter(exchange("/report-service/api/reports/summary", "MANAGER"), chain).block();

        assertThat(forwarded.get()).isNotNull();
    }

    @Test
    void internalKey_replacesClientSuppliedValue() {
        MockServerWebExchange ex = MockServerWebExchange.from(MockServerHttpRequest
                .get("/product-service/api/products").header("X-Internal-Key", "forged").build());
        new InternalKeyFilter("real").filter(ex, chain).block();

        assertThat(forwarded.get().getRequest().getHeaders().getFirst("X-Internal-Key"))
                .isEqualTo("real");
    }

    @Test
    void circuitBreaker_returnsFallbackWhenServiceFails() {
        MockServerWebExchange ex = exchange("/order-service/api/orders", "USER");
        new CircuitBreakerFilter()
                .filter(ex, e -> Mono.error(new IllegalStateException("down"))).block();

        assertThat(ex.getResponse().getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }
}
