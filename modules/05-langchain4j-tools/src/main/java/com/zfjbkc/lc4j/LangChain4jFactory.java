package com.zfjbkc.lc4j;

import com.zfjbkc.hello.config.LlmSettingsLoader;
import com.zfjbkc.hello.model.LlmSettings;
import com.zfjbkc.lc4j.tool.DemoTools;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;

/**
 * 从仓库配置装配 OpenAI 兼容 ChatModel 与带工具的 Assistant。
 */
public final class LangChain4jFactory {

    private LangChain4jFactory() {
    }

    /**
     * @param projectRoot 仓库根（含 {@code config/llm-settings.json} 与 {@code doc/}）
     * @return 已挂载 DemoTools 的 Assistant
     */
    public static Assistant createAssistant(Path projectRoot) {
        Objects.requireNonNull(projectRoot, "projectRoot");
        LlmSettings settings = LlmSettingsLoader.load(projectRoot);
        ChatModel model = OpenAiChatModel.builder()
                .baseUrl(settings.baseUrl())
                .apiKey(settings.apiKey())
                .modelName(settings.model())
                .timeout(Duration.ofSeconds(60))
                .logRequests(false)
                .logResponses(false)
                .build();
        return AiServices.builder(Assistant.class)
                .chatModel(model)
                .tools(new DemoTools(projectRoot))
                .build();
    }
}
