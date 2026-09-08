package com.zfjbkc.obs;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChatMetricsTest {

    private ChatMetrics metrics;

    @BeforeEach
    void setUp() {
        metrics = new ChatMetrics();
    }

    @Test
    void recordSuccess_incrementsCallsAndLatency() {
        metrics.recordSuccess(120);

        assertEquals(1, metrics.getTotalCalls());
        assertEquals(0, metrics.getFailures());
        assertEquals(120, metrics.getLastLatencyMs());
    }

    @Test
    void recordFailure_incrementsCallsAndFailures() {
        metrics.recordFailure(80);

        assertEquals(1, metrics.getTotalCalls());
        assertEquals(1, metrics.getFailures());
        assertEquals(80, metrics.getLastLatencyMs());
    }

    @Test
    void recordToolHit_incrementsToolHits() {
        metrics.recordToolHit();
        metrics.recordToolHit();

        assertEquals(2, metrics.getToolHits());
    }
}
