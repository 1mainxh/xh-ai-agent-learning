package com.zfjbkc.obs.web;

/**
 * {@code GET /api/metrics} 进程内计数快照。
 *
 * @param calls         总调用次数（成功 + 失败）
 * @param failures      失败次数
 * @param toolHits      工具命中次数
 * @param lastLatencyMs 最近一次调用耗时（毫秒）
 * @param breakerOpen   教学熔断是否处于开路
 */
public record MetricsSnapshot(long calls, long failures, long toolHits, long lastLatencyMs, boolean breakerOpen) {
}
