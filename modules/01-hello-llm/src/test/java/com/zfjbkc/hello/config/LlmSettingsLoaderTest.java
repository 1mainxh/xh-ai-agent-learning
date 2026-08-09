package com.zfjbkc.hello.config;

import com.zfjbkc.hello.model.LlmSettings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LlmSettingsLoaderTest {

    @TempDir
    Path tempDir;

    @Test
    void load_readsExternalConfigFile() throws Exception {
        Path configDir = tempDir.resolve("config");
        Files.createDirectories(configDir);
        Files.writeString(
                configDir.resolve("llm-settings.json"),
                """
                        {
                          "baseUrl": "https://example.com",
                          "model": "demo-model",
                          "apiKey": "sk-test-key"
                        }
                        """,
                StandardCharsets.UTF_8
        );

        LlmSettings settings = LlmSettingsLoader.load(tempDir);

        assertEquals("https://example.com", settings.baseUrl());
        assertEquals("demo-model", settings.model());
        assertEquals("sk-test-key", settings.apiKey());
    }

    @Test
    void load_throwsWhenConfigMissing() {
        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> LlmSettingsLoader.load(tempDir)
        );
        assertEquals(true, ex.getMessage().contains("Config file not found"));
    }
}
