package com.zfjbkc.obs;

import java.util.concurrent.atomic.AtomicLong;

/**
 * 聊天调用进程内指标计数器，线程安全，供 {@code /api/metrics} 快照读取。
 */
public class ChatMetrics {

    private final AtomicLong totalCalls = new AtomicLong();
    private final AtomicLong failures = new AtomicLong();
    private final AtomicLong toolHits = new AtomicLong();
    private final AtomicLong lastLatencyMs = new AtomicLong();

    /**
     * 记录一次成功调用及其耗时。
     *
     * @param latencyMs 本次调用耗时（毫秒）
     */
    public void recordSuccess(long latencyMs) {
        totalCalls.incrementAndGet();
        lastLatencyMs.set(latencyMs);
    }

    /**
     * 记录一次失败调用及其耗时。
     *
     * @param latencyMs 本次调用耗时（毫秒）
     */
    public void recordFailure(long latencyMs) {
        totalCalls.incrementAndGet();
        failures.incrementAndGet();
        lastLatencyMs.set(latencyMs);
    }

    /**
     * 记录一次工具命中。
     */
    public void recordToolHit() {
        toolHits.incrementAndGet();
    }

    /** @return 总调用次数（成功 + 失败） */
    public long getTotalCalls() {
        return totalCalls.get();
    }

    /** @return 失败次数 */
    public long getFailures() {
        return failures.get();
    }

    /** @return 工具命中次数 */
    public long getToolHits() {
        return toolHits.get();
    }

    /** @return 最近一次调用的耗时（毫秒） */
    public long getLastLatencyMs() {
        return lastLatencyMs.get();
    }
}
