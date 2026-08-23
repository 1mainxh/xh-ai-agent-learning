package com.zfjbkc.agent.loop;

import com.zfjbkc.agent.llm.LlmTextClient;
import com.zfjbkc.agent.tool.CalcTool;
import com.zfjbkc.agent.tool.NowTool;
import com.zfjbkc.agent.tool.ToolRegistry;
import com.zfjbkc.hello.model.ChatMessage;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MiniAgentLoopTest {

    @Test
    void run_toolThenFinal() {
        AtomicInteger calls = new AtomicInteger();
        LlmTextClient llm = (messages, temperature, maxTokens) -> {
            int n = calls.incrementAndGet();
            if (n == 1) {
                return "{\"type\":\"tool_call\",\"tool\":\"calc\",\"args\":{\"op\":\"add\",\"a\":2,\"b\":3}}";
            }
            return "{\"type\":\"final\",\"answer\":\"2+3=5\"}";
        };
        ToolRegistry registry = new ToolRegistry().register(new CalcTool()).register(new NowTool());
        MiniAgentLoop loop = new MiniAgentLoop(llm, registry, 5);

        AgentRunResult result = loop.run("算一下 2+3", 0.0);
        assertEquals("2+3=5", result.finalAnswer());
        assertEquals(2, calls.get());
        assertTrue(result.trace().stream().anyMatch(s -> s.contains("calc")));
    }

    @Test
    void run_stopsAtMaxSteps() {
        LlmTextClient llm = (messages, temperature, maxTokens) ->
                "{\"type\":\"tool_call\",\"tool\":\"now\",\"args\":{}}";
        ToolRegistry registry = new ToolRegistry().register(new NowTool());
        MiniAgentLoop loop = new MiniAgentLoop(llm, registry, 2);

        assertThrows(IllegalStateException.class, () -> loop.run("一直查时间", 0.0));
    }

    @Test
    void run_unknownToolBecomesObservation() {
        List<String> secondRoundJoined = new ArrayList<>();
        AtomicInteger calls = new AtomicInteger();
        LlmTextClient llm = (messages, temperature, maxTokens) -> {
            int n = calls.incrementAndGet();
            if (n == 1) {
                return "{\"type\":\"tool_call\",\"tool\":\"boom\",\"args\":{}}";
            }
            String joined = messages.stream().map(ChatMessage::content).reduce("", (a, b) -> a + "\n" + b);
            secondRoundJoined.add(joined);
            return "{\"type\":\"final\",\"answer\":\"工具不存在，已结束\"}";
        };
        MiniAgentLoop loop = new MiniAgentLoop(llm, new ToolRegistry().register(new NowTool()), 5);
        AgentRunResult result = loop.run("调用不存在的工具", 0.0);
        assertTrue(result.finalAnswer().contains("结束") || result.finalAnswer().contains("不存在"));
        assertTrue(secondRoundJoined.get(0).contains("unknown tool") || secondRoundJoined.get(0).contains("boom"));
    }
}
