package com.zfjbkc.agent.loop;

import com.zfjbkc.agent.action.ActionParser;
import com.zfjbkc.agent.action.ActionType;
import com.zfjbkc.agent.action.AgentAction;
import com.zfjbkc.agent.llm.LlmTextClient;
import com.zfjbkc.agent.prompt.AgentPromptTemplate;
import com.zfjbkc.agent.tool.ToolRegistry;
import com.zfjbkc.agent.tool.ToolResult;
import com.zfjbkc.hello.model.ChatMessage;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 手写伪 Agent 循环：决策 → 工具 → 观察 → 再决策。
 *
 * <p>无 Spring AI / LangChain4j；护栏包括 maxSteps、工具白名单、动作 JSON 校验重试。
 */
public final class MiniAgentLoop {

    private final LlmTextClient llm;
    private final ToolRegistry registry;
    private final ActionParser parser;
    private final int maxSteps;
    private final int maxParseRetries;

    /**
     * @param llm      决策模型客户端
     * @param registry 工具白名单
     * @param maxSteps 最大决策步数（含 final）；防止无限循环
     */
    public MiniAgentLoop(LlmTextClient llm, ToolRegistry registry, int maxSteps) {
        this(llm, registry, maxSteps, 2, new ActionParser());
    }

    /**
     * @param llm             决策模型客户端
     * @param registry        工具白名单
     * @param maxSteps        最大决策步数
     * @param maxParseRetries 单步内动作 JSON 解析失败的最大重试次数
     * @param parser          动作解析器
     */
    public MiniAgentLoop(
            LlmTextClient llm,
            ToolRegistry registry,
            int maxSteps,
            int maxParseRetries,
            ActionParser parser
    ) {
        if (maxSteps < 1) {
            throw new IllegalArgumentException("maxSteps must be >= 1");
        }
        if (maxParseRetries < 1) {
            throw new IllegalArgumentException("maxParseRetries must be >= 1");
        }
        this.llm = Objects.requireNonNull(llm, "llm");
        this.registry = Objects.requireNonNull(registry, "registry");
        this.parser = Objects.requireNonNull(parser, "parser");
        this.maxSteps = maxSteps;
        this.maxParseRetries = maxParseRetries;
    }

    /**
     * 运行直到 final 或步数耗尽。
     *
     * @param goal        用户目标
     * @param temperature 决策温度（演示建议偏低）
     * @return 最终答案与轨迹
     * @throws IllegalStateException 达到 maxSteps 仍未 final，或解析持续失败时
     */
    public AgentRunResult run(String goal, double temperature) {
        List<String> transcript = new ArrayList<>();
        List<String> trace = new ArrayList<>();

        for (int step = 1; step <= maxSteps; step++) {
            AgentAction action = decide(goal, transcript, temperature, step);
            if (action.type() == ActionType.FINAL) {
                trace.add("step" + step + " final: " + action.answer());
                return new AgentRunResult(action.answer(), List.copyOf(trace));
            }

            trace.add("step" + step + " tool_call: " + action.tool() + " args=" + action.args());
            ToolResult observation = registry.execute(action.tool(), action.args());
            String obsLine = "observation(" + action.tool() + ", ok=" + observation.ok() + "): "
                    + observation.output();
            transcript.add("action: tool_call " + action.tool() + " " + action.args());
            transcript.add(obsLine);
            trace.add(obsLine);
        }
        throw new IllegalStateException("Agent exceeded maxSteps=" + maxSteps + " without final answer");
    }

    private AgentAction decide(String goal, List<String> transcript, double temperature, int step) {
        String lastError = null;
        for (int attempt = 1; attempt <= maxParseRetries; attempt++) {
            List<ChatMessage> messages = AgentPromptTemplate.build(goal, registry, transcript, lastError);
            String raw = llm.complete(messages, temperature, 256);
            try {
                return parser.parse(raw);
            } catch (IllegalArgumentException e) {
                lastError = e.getMessage();
            }
        }
        throw new IllegalStateException(
                "Failed to parse action at step " + step + " after " + maxParseRetries
                        + " retries; lastError=" + lastError
        );
    }
}
