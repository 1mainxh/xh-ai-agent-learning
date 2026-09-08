package com.zfjbkc.obs.web;

import com.zfjbkc.obs.ChatMetrics;
import com.zfjbkc.obs.SimpleCircuitBreaker;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 进程内聊天指标快照，便于演练时观察失败率与熔断状态。
 */
@RestController
@RequestMapping("/api/metrics")
public class MetricsController {

    private final ChatMetrics chatMetrics;
    private final SimpleCircuitBreaker circuitBreaker;

    /**
     * @param chatMetrics    调用计数器
     * @param circuitBreaker 教学熔断
     */
    public MetricsController(ChatMetrics chatMetrics, SimpleCircuitBreaker circuitBreaker) {
        this.chatMetrics = chatMetrics;
        this.circuitBreaker = circuitBreaker;
    }

    /**
     * @return 当前进程的 calls/failures/toolHits/lastLatencyMs 与 breakerOpen
     */
    @GetMapping
    public MetricsSnapshot snapshot() {
        return new MetricsSnapshot(
                chatMetrics.getTotalCalls(),
                chatMetrics.getFailures(),
                chatMetrics.getToolHits(),
                chatMetrics.getLastLatencyMs(),
                circuitBreaker.isOpen());
    }
}
