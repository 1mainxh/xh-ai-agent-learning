package com.zfjbkc.agent.action;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.zfjbkc.agent.json.JsonExtractor;

/**
 * 解析并校验 Agent 动作 JSON。
 *
 * <p>延续 Week2「契约优先」：非法 type / 缺字段直接失败，由上层决定是否重试。
 */
public final class ActionParser {

    /**
     * 将模型原文解析为 {@link AgentAction}。
     *
     * @param raw 模型原始输出
     * @return 合法动作
     * @throws IllegalArgumentException JSON 缺失或契约不满足时
     */
    public AgentAction parse(String raw) {
        String json = JsonExtractor.extractObject(raw);
        JSONObject root;
        try {
            root = JSON.parseObject(json);
        } catch (Exception e) {
            throw new IllegalArgumentException("invalid action JSON: " + e.getMessage(), e);
        }
        if (root == null) {
            throw new IllegalArgumentException("invalid action JSON: empty");
        }
        String type = root.getString("type");
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("missing field: type");
        }
        String normalized = type.trim().toLowerCase();
        if ("tool_call".equals(normalized)) {
            String tool = root.getString("tool");
            if (tool == null || tool.isBlank()) {
                throw new IllegalArgumentException("tool_call missing field: tool");
            }
            JSONObject args = root.getJSONObject("args");
            if (args == null) {
                args = new JSONObject();
            }
            return AgentAction.toolCall(tool.trim(), args);
        }
        if ("final".equals(normalized)) {
            String answer = root.getString("answer");
            if (answer == null || answer.isBlank()) {
                throw new IllegalArgumentException("final missing field: answer");
            }
            return AgentAction.finale(answer.trim());
        }
        throw new IllegalArgumentException("unknown action type: " + type + ", allowed=tool_call|final");
    }
}
