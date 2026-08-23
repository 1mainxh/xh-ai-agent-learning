package com.zfjbkc.agent;

import com.zfjbkc.agent.llm.OpenAiLlmTextClient;
import com.zfjbkc.agent.loop.AgentRunResult;
import com.zfjbkc.agent.loop.MiniAgentLoop;
import com.zfjbkc.agent.tool.CalcTool;
import com.zfjbkc.agent.tool.NowTool;
import com.zfjbkc.agent.tool.ReadDocTool;
import com.zfjbkc.agent.tool.ToolRegistry;
import com.zfjbkc.agent.util.ProjectRoots;
import com.zfjbkc.hello.client.JdkHttpTransport;
import com.zfjbkc.hello.client.OpenAiCompatibleChatClient;
import com.zfjbkc.hello.config.LlmSettingsLoader;
import com.zfjbkc.hello.model.LlmSettings;

import java.nio.file.Path;

/**
 * Week 3 Demo：手写伪 Agent 循环。
 *
 * <pre>
 * mvn -s .mvn/local-settings.xml -pl modules/03-mini-agent-loop -am install -DskipTests
 * mvn -s .mvn/local-settings.xml -pl modules/03-mini-agent-loop exec:java
 * </pre>
 */
public final class MiniAgentApp {

    public static void main(String[] args) {
        Path root = ProjectRoots.resolve();
        LlmSettings settings = LlmSettingsLoader.load(root);
        OpenAiCompatibleChatClient chat = new OpenAiCompatibleChatClient(
                settings,
                new JdkHttpTransport(settings.apiKey())
        );

        ToolRegistry registry = new ToolRegistry()
                .register(new NowTool())
                .register(new CalcTool())
                .register(new ReadDocTool(root));

        MiniAgentLoop loop = new MiniAgentLoop(new OpenAiLlmTextClient(chat), registry, 6);

        String goal = args.length > 0
                ? String.join(" ", args)
                : "先查询当前时间（Asia/Shanghai），再计算 19*3，最后用一句话汇总结果。";

        System.out.println("=== Week3 Mini Agent Loop ===");
        System.out.println("model=" + settings.model());
        System.out.println("goal=" + goal);
        System.out.println();

        AgentRunResult result = loop.run(goal, 0.1);
        System.out.println("--- trace ---");
        for (String line : result.trace()) {
            System.out.println(line);
        }
        System.out.println();
        System.out.println("--- final ---");
        System.out.println(result.finalAnswer());
    }
}
