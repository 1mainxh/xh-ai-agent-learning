package com.zfjbkc.agent.tool;

import com.alibaba.fastjson2.JSONObject;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * 工具白名单注册表。
 *
 * <p>只有注册过的工具可被调用；未知工具返回失败观察，而不是让循环崩溃。
 */
public final class ToolRegistry {

    private final Map<String, Tool> tools = new LinkedHashMap<>();

    /**
     * 注册工具；同名覆盖需避免，这里直接拒绝重复。
     *
     * @param tool 本地工具
     * @return this，便于链式注册
     */
    public ToolRegistry register(Tool tool) {
        Objects.requireNonNull(tool, "tool");
        if (tools.containsKey(tool.name())) {
            throw new IllegalArgumentException("duplicate tool: " + tool.name());
        }
        tools.put(tool.name(), tool);
        return this;
    }

    /**
     * @return 已注册工具集合（顺序稳定，便于 Prompt 罗列）
     */
    public Collection<Tool> all() {
        return tools.values();
    }

    /**
     * 按名称查找工具。
     */
    public Optional<Tool> find(String name) {
        if (name == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(tools.get(name));
    }

    /**
     * 执行工具；未知工具转为失败观察。
     *
     * @param name 工具名
     * @param args 参数
     * @return 观察结果
     */
    public ToolResult execute(String name, JSONObject args) {
        Optional<Tool> tool = find(name);
        if (tool.isEmpty()) {
            return ToolResult.failure("unknown tool: " + name + ", allowed=" + tools.keySet());
        }
        try {
            return tool.get().execute(args == null ? new JSONObject() : args);
        } catch (RuntimeException e) {
            return ToolResult.failure("tool '" + name + "' failed: " + e.getMessage());
        }
    }
}
