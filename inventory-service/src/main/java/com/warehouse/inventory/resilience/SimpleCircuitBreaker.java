package com.warehouse.inventory.resilience;

import java.util.function.LongSupplier;

/**
 * Small circuit breaker. After "threshold" consecutive failures the circuit
 * opens and calls fail fast; after "openMillis" one trial call is let through.
 */
public class SimpleCircuitBreaker {

    private final int threshold;
    private final long openMillis;
    private final LongSupplier clock;

    private int failures;
    private long openedAt = -1;

    public SimpleCircuitBreaker(int threshold, long openMillis) {
        this(threshold, openMillis, System::currentTimeMillis);
    }

    public SimpleCircuitBreaker(int threshold, long openMillis, LongSupplier clock) {
        this.threshold = threshold;
        this.openMillis = openMillis;
        this.clock = clock;
    }

    public synchronized boolean allowRequest() {
        if (openedAt < 0) {
            return true;
        }
        if (clock.getAsLong() - openedAt >= openMillis) {
            openedAt = clock.getAsLong(); // half-open: one trial per window
            return true;
        }
        return false;
    }

    public synchronized void recordSuccess() {
        failures = 0;
        openedAt = -1;
    }

    public synchronized void recordFailure() {
        failures++;
        if (failures >= threshold) {
            openedAt = clock.getAsLong();
        }
    }

    public synchronized boolean isOpen() {
        return openedAt >= 0;
    }
}
