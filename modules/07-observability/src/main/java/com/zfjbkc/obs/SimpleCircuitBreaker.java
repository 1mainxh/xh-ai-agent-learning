package com.zfjbkc.obs;

import java.util.function.LongSupplier;

/**
 * 教学版简易熔断器：基于滑动窗口失败率决定是否拒绝请求。
 * <p>
 * 窗口内失败率超过阈值时进入开路状态，持续 {@code openMillis} 毫秒后自动恢复。
 */
public class SimpleCircuitBreaker {

    private final int windowSize;
    private final double failureRateThreshold;
    private final long openMillis;
    private final LongSupplier clock;

    private final boolean[] results;
    private int index;
    private int count;

    private long openUntilMillis;

    /**
     * 使用系统时钟构造熔断器。
     *
     * @param windowSize            滑动窗口大小（最近 N 次调用）
     * @param failureRateThreshold  失败率阈值（0.0–1.0），超过则开路
     * @param openMillis            开路持续时间（毫秒）
     */
    public SimpleCircuitBreaker(int windowSize, double failureRateThreshold, long openMillis) {
        this(windowSize, failureRateThreshold, openMillis, System::currentTimeMillis);
    }

    /**
     * 使用可注入时钟构造熔断器，便于单测控制时间流逝。
     *
     * @param windowSize            滑动窗口大小
     * @param failureRateThreshold  失败率阈值
     * @param openMillis            开路持续时间（毫秒）
     * @param clock                 当前时间毫秒供应器
     */
    public SimpleCircuitBreaker(int windowSize, double failureRateThreshold, long openMillis,
                                LongSupplier clock) {
        if (windowSize <= 0) {
            throw new IllegalArgumentException("windowSize must be positive");
        }
        if (failureRateThreshold < 0.0 || failureRateThreshold > 1.0) {
            throw new IllegalArgumentException("failureRateThreshold must be between 0.0 and 1.0");
        }
        this.windowSize = windowSize;
        this.failureRateThreshold = failureRateThreshold;
        this.openMillis = openMillis;
        this.clock = clock;
        this.results = new boolean[windowSize];
    }

    /**
     * 是否允许新请求通过。开路期间返回 {@code false}，开路时间过后自动恢复。
     */
    public boolean allowRequest() {
        if (isOpen()) {
            return false;
        }
        return true;
    }

    /** 记录一次成功调用。 */
    public void recordSuccess() {
        addResult(true);
    }

    /** 记录一次失败调用，并检查是否应触发开路。 */
    public void recordFailure() {
        addResult(false);
        if (shouldTrip()) {
            openUntilMillis = clock.getAsLong() + openMillis;
        }
    }

    /** @return 当前是否处于开路状态 */
    public boolean isOpen() {
        long now = clock.getAsLong();
        if (openUntilMillis > 0 && now >= openUntilMillis) {
            openUntilMillis = 0;
        }
        return openUntilMillis > 0 && now < openUntilMillis;
    }

    private void addResult(boolean success) {
        results[index] = success;
        index = (index + 1) % windowSize;
        if (count < windowSize) {
            count++;
        }
    }

    private boolean shouldTrip() {
        if (count == 0) {
            return false;
        }
        int failures = 0;
        for (int i = 0; i < count; i++) {
            if (!results[i]) {
                failures++;
            }
        }
        return (double) failures / count >= failureRateThreshold;
    }
}
