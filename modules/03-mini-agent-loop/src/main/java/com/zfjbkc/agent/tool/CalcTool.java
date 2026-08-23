package com.zfjbkc.agent.tool;

import com.alibaba.fastjson2.JSONObject;

/**
 * 四则运算工具（演示用，非通用表达式引擎）。
 *
 * <p>参数：{@code op}=add|sub|mul|div，以及数值 {@code a}/{@code b}。
 */
public final class CalcTool implements Tool {

    @Override
    public String name() {
        return "calc";
    }

    @Override
    public String description() {
        return "四则运算。args: {\"op\":\"add|sub|mul|div\",\"a\":number,\"b\":number}";
    }

    @Override
    public ToolResult execute(JSONObject args) {
        if (args == null) {
            return ToolResult.failure("missing args");
        }
        String op = args.getString("op");
        if (op == null || op.isBlank()) {
            return ToolResult.failure("missing field: op");
        }
        if (!args.containsKey("a") || !args.containsKey("b")) {
            return ToolResult.failure("missing field: a or b");
        }
        double a;
        double b;
        try {
            a = args.getDoubleValue("a");
            b = args.getDoubleValue("b");
        } catch (Exception e) {
            return ToolResult.failure("a/b must be numbers");
        }
        return switch (op.trim().toLowerCase()) {
            case "add" -> ToolResult.success(format(a + b));
            case "sub" -> ToolResult.success(format(a - b));
            case "mul" -> ToolResult.success(format(a * b));
            case "div" -> {
                if (b == 0.0) {
                    yield ToolResult.failure("division by zero");
                }
                yield ToolResult.success(format(a / b));
            }
            default -> ToolResult.failure("unknown op: " + op + ", allowed=add|sub|mul|div");
        };
    }

    private static String format(double value) {
        if (Math.rint(value) == value && !Double.isInfinite(value)) {
            return Long.toString((long) value);
        }
        return Double.toString(value);
    }
}
