package com.zfjbkc.agent.tool;

/**
 * 工具执行结果。
 *
 * <p>失败不抛到循环外层（未知工具除外策略由 Registry 处理），而是变成观察文本，
 * 让模型有机会改选工具或直接 final。
 *
 * @param ok     是否执行成功
 * @param output 观察文本（成功结果或错误说明）
 */
public record ToolResult(boolean ok, String output) {

    public static ToolResult success(String output) {
        return new ToolResult(true, output);
    }

    public static ToolResult failure(String output) {
        return new ToolResult(false, output);
    }
}
