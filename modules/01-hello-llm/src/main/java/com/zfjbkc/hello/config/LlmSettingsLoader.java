package com.zfjbkc.hello.config;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.zfjbkc.hello.model.LlmSettings;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 从外部配置文件 {@code config/llm-settings.json} 读取 LLM 配置。
 * <p>
 * 可选覆盖：环境变量 / 系统属性（便于临时调试）。
 */
public final class LlmSettingsLoader {

    public static final String DEFAULT_BASE_URL = "https://api.deepseek.com";
    public static final String DEFAULT_MODEL = "deepseek-chat";
    public static final String CONFIG_RELATIVE_PATH = "config/llm-settings.json";

    private LlmSettingsLoader() {
    }

    public static LlmSettings load(Path projectRoot) {
        Path configFile = projectRoot.resolve(CONFIG_RELATIVE_PATH);
        JSONObject fileConfig = readConfigFile(configFile);

        String baseUrl = firstNonBlank(
                System.getenv("LLM_BASE_URL"),
                System.getProperty("llm.baseUrl"),
                fileConfig.getString("baseUrl"),
                DEFAULT_BASE_URL
        );
        String model = firstNonBlank(
                System.getenv("LLM_MODEL"),
                System.getProperty("llm.model"),
                fileConfig.getString("model"),
                DEFAULT_MODEL
        );
        String apiKey = firstNonBlank(
                System.getenv("LLM_API_KEY"),
                System.getProperty("llm.apiKey"),
                fileConfig.getString("apiKey")
        );
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "Missing apiKey. Set it in " + CONFIG_RELATIVE_PATH
                            + " (see config/llm-settings.example.json), or export LLM_API_KEY"
            );
        }
        return new LlmSettings(baseUrl, apiKey, model);
    }

    private static JSONObject readConfigFile(Path configFile) {
        if (!Files.isRegularFile(configFile)) {
            throw new IllegalStateException(
                    "Config file not found: " + configFile.toAbsolutePath()
                            + ". Copy config/llm-settings.example.json to config/llm-settings.json and fill apiKey."
            );
        }
        try {
            String text = Files.readString(configFile, StandardCharsets.UTF_8);
            JSONObject root = JSON.parseObject(text);
            if (root == null) {
                throw new IllegalStateException("Config file is empty or invalid JSON: " + configFile);
            }
            return root;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to read " + configFile + ": " + e.getMessage(), e);
        }
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }
}
