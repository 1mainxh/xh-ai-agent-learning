package com.zfjbkc.hello;

import com.zfjbkc.hello.client.JdkHttpTransport;
import com.zfjbkc.hello.client.OpenAiCompatibleChatClient;
import com.zfjbkc.hello.config.LlmSettingsLoader;
import com.zfjbkc.hello.model.ChatMessage;
import com.zfjbkc.hello.model.ChatRequest;
import com.zfjbkc.hello.model.ChatResponse;
import com.zfjbkc.hello.model.LlmSettings;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Week 1 Demo：OpenAI 兼容接口的同步调用 + SSE 流式调用。
 *
 * <pre>
 * mvn -s .mvn/local-settings.xml -pl modules/01-hello-llm -am exec:java
 * </pre>
 */
public final class HelloLlmApp {

    public static void main(String[] args) {
        Path projectRoot = resolveProjectRoot();
        LlmSettings settings = LlmSettingsLoader.load(projectRoot);
        OpenAiCompatibleChatClient client = new OpenAiCompatibleChatClient(
                settings,
                new JdkHttpTransport(settings.apiKey())
        );

        System.out.println("=== HelloLLM Week1 ===");
        System.out.println("baseUrl = " + settings.baseUrl());
        System.out.println("model   = " + settings.model());
        System.out.println();

        runSync(client);
        System.out.println();
        runStream(client);
    }

    private static void runSync(OpenAiCompatibleChatClient client) {
        System.out.println("--- sync ---");
        ChatResponse response = client.chatSync(new ChatRequest(
                List.of(
                        ChatMessage.system("你是简洁的助手，用中文回答。"),
                        ChatMessage.user("用一句话介绍你自己，并说明 token 是什么。")
                ),
                0.2,
                256,
                false
        ));
        System.out.println(response.content());
        System.out.printf(
                "finish=%s prompt=%d completion=%d total=%d%n",
                response.finishReason(),
                response.usage().promptTokens(),
                response.usage().completionTokens(),
                response.usage().totalTokens()
        );
    }

    private static void runStream(OpenAiCompatibleChatClient client) {
        System.out.println("--- stream ---");
        String full = client.chatStream(
                new ChatRequest(
                        List.of(
                                ChatMessage.system("你是简洁的助手，用中文回答。"),
                                ChatMessage.user("人为什么会陷入虚无？")
                        ),
                        0.2,
                        256,
                        true
                ),
                delta -> System.out.print(delta),
                finish -> System.out.println("\n[finish_reason=" + finish + "]")
        );
        System.out.println("\n[aggregated length=" + full.length() + "]");
    }

    private static Path resolveProjectRoot() {
        Path cwd = Path.of("").toAbsolutePath().normalize();
        if (cwd.getFileName() != null && "01-hello-llm".equals(cwd.getFileName().toString())) {
            return cwd.getParent().getParent();
        }
        if (Files.exists(cwd.resolve("config/llm-settings.json"))
                || Files.exists(cwd.resolve("config/llm-settings.example.json"))
                || Files.exists(cwd.resolve("modules"))) {
            return cwd;
        }
        Path parent = cwd.getParent();
        if (parent != null && Files.exists(parent.resolve("config/llm-settings.json"))) {
            return parent;
        }
        return cwd;
    }
}
