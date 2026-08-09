package com.zfjbkc.hello.model;

import java.util.Objects;

public record LlmSettings(String baseUrl, String apiKey, String model) {

    public LlmSettings {
        Objects.requireNonNull(baseUrl, "baseUrl");
        Objects.requireNonNull(apiKey, "apiKey");
        Objects.requireNonNull(model, "model");
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
    }

    public String chatCompletionsUrl() {
        return baseUrl + "/chat/completions";
    }
}
