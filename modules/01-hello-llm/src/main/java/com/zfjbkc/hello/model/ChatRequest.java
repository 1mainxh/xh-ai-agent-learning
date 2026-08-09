package com.zfjbkc.hello.model;

import java.util.List;
import java.util.Objects;

public record ChatRequest(
        List<ChatMessage> messages,
        Double temperature,
        Integer maxTokens,
        boolean stream
) {
    public ChatRequest {
        Objects.requireNonNull(messages, "messages");
        if (messages.isEmpty()) {
            throw new IllegalArgumentException("messages must not be empty");
        }
    }

    public ChatRequest withStream(boolean streamFlag) {
        return new ChatRequest(messages, temperature, maxTokens, streamFlag);
    }
}
