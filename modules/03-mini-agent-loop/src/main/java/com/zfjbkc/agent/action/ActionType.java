package com.zfjbkc.agent.action;

/**
 * Agent 单步动作类型。
 *
 * <p>刻意只保留两类：调用工具或给出最终答案，避免「思考散文」进入主循环。
 */
public enum ActionType {
    TOOL_CALL,
    FINAL
}
