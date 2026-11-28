package com.warehouse.inventory.resilience;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

class SimpleCircuitBreakerTest {

    private final AtomicLong now = new AtomicLong(0);
    private final SimpleCircuitBreaker breaker = new SimpleCircuitBreaker(2, 1000, now::get);

    @Test
    void opensAfterThresholdFailures() {
        breaker.recordFailure();
        assertThat(breaker.allowRequest()).isTrue();
        breaker.recordFailure();

        assertThat(breaker.isOpen()).isTrue();
        assertThat(breaker.allowRequest()).isFalse();
    }

    @Test
    void allowsOneTrialAfterWaitAndClosesOnSuccess() {
        breaker.recordFailure();
        breaker.recordFailure();
        now.set(1000);

        assertThat(breaker.allowRequest()).isTrue();
        assertThat(breaker.allowRequest()).isFalse();

        breaker.recordSuccess();
        assertThat(breaker.isOpen()).isFalse();
    }
}
