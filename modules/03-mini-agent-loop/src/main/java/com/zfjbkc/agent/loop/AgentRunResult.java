package com.zfjbkc.agent.loop;

import java.util.List;

/**
 * 一次 Agent 运行结果。
 *
 * @param finalAnswer 最终回答
 * @param trace       人类可读轨迹（决策/观察），便于演示与笔记
 */
public record AgentRunResult(String finalAnswer, List<String> trace) {
}
