package com.zfjbkc.agent.action;

import com.alibaba.fastjson2.JSONObject;

/**
 * 模型输出的一步结构化动作。
 *
 * @param type   {@link ActionType#TOOL_CALL} 或 {@link ActionType#FINAL}
 * @param tool   工具名；仅 tool_call 时有值
 * @param args   工具参数；仅 tool_call 时有值，可为空对象
 * @param answer 最终回答；仅 final 时有值
 */
public record AgentAction(ActionType type, String tool, JSONObject args, String answer) {

    /**
     * 构造工具调用动作。
     */
    public static AgentAction toolCall(String tool, JSONObject args) {
        return new AgentAction(ActionType.TOOL_CALL, tool, args == null ? new JSONObject() : args, null);
    }

    /**
     * 构造最终回答动作。
     */
    public static AgentAction finale(String answer) {
        return new AgentAction(ActionType.FINAL, null, null, answer);
    }
}
