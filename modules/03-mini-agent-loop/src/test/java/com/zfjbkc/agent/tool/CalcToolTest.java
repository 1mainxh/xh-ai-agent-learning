package com.zfjbkc.agent.tool;

import com.alibaba.fastjson2.JSONObject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalcToolTest {

    private final CalcTool tool = new CalcTool();

    @Test
    void execute_addsTwoNumbers() {
        JSONObject args = new JSONObject();
        args.put("op", "add");
        args.put("a", 2);
        args.put("b", 3);
        ToolResult result = tool.execute(args);
        assertTrue(result.ok());
        assertEquals("5", result.output());
    }

    @Test
    void execute_rejectsUnknownOp() {
        JSONObject args = new JSONObject();
        args.put("op", "pow");
        args.put("a", 2);
        args.put("b", 3);
        ToolResult result = tool.execute(args);
        assertTrue(!result.ok());
        assertTrue(result.output().contains("op"));
    }
}
