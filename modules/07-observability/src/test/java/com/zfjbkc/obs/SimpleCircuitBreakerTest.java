package com.zfjbkc.obs;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimpleCircuitBreakerTest {

    @Test
    void opensWhenFailureRateExceedsThreshold() {
        SimpleCircuitBreaker breaker = new SimpleCircuitBreaker(4, 0.5, 30_000);

        breaker.recordSuccess();
        breaker.recordFailure();
        breaker.recordFailure();

        assertTrue(breaker.isOpen());
        assertFalse(breaker.allowRequest());
    }

    @Test
    void recoversAfterOpenDuration() {
        AtomicLong now = new AtomicLong(1_000L);
        SimpleCircuitBreaker breaker = new SimpleCircuitBreaker(2, 0.5, 100, now::get);

        breaker.recordFailure();
        breaker.recordFailure();
        assertTrue(breaker.isOpen());
        assertFalse(breaker.allowRequest());

        now.set(1_200L);
        assertFalse(breaker.isOpen());
        assertTrue(breaker.allowRequest());
    }
}
