package com.zfjbkc.springai;

import com.zfjbkc.hello.config.LlmSettingsLoader;
import com.zfjbkc.hello.model.LlmSettings;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.MapPropertySource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * 在 Spring 环境就绪前，把仓库根目录的 {@code config/llm-settings.json} 注入为属性。
 *
 * <p>这样既复用 Week1 配置约定，又让 {@code spring.ai.openai.*} 自动装配生效。
 */
public final class LlmSettingsEnvironmentListener
        implements ApplicationListener<ApplicationEnvironmentPreparedEvent> {

    @Override
    public void onApplicationEvent(ApplicationEnvironmentPreparedEvent event) {
        Path root = resolveProjectRoot();
        LlmSettings settings = LlmSettingsLoader.load(root);
        Map<String, Object> props = new HashMap<>();
        props.put("llm.project-root", root.toAbsolutePath().toString());
        props.put("spring.ai.openai.api-key", settings.apiKey());
        props.put("spring.ai.openai.base-url", settings.baseUrl());
        props.put("spring.ai.openai.chat.options.model", settings.model());
        // DeepSeek / OpenAI 兼容网关通常走 /v1；Spring AI OpenAI 客户端会拼接路径
        event.getEnvironment().getPropertySources()
                .addFirst(new MapPropertySource("llm-settings-json", props));
    }

    private static Path resolveProjectRoot() {
        Path cwd = Path.of("").toAbsolutePath().normalize();
        if (cwd.getFileName() != null && "04-spring-ai-tools".equals(cwd.getFileName().toString())) {
            return cwd.getParent().getParent();
        }
        if (Files.exists(cwd.resolve("config/llm-settings.json"))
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
