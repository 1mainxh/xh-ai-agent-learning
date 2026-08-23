package com.zfjbkc.agent.llm;

import com.zfjbkc.hello.client.OpenAiCompatibleChatClient;
import com.zfjbkc.hello.model.ChatMessage;
import com.zfjbkc.hello.model.ChatRequest;
import com.zfjbkc.hello.model.ChatResponse;

import java.util.List;
import java.util.Objects;

/**
 * Week1 OpenAI 兼容客户端的同步适配器。
 */
public final class OpenAiLlmTextClient implements LlmTextClient {

    private final OpenAiCompatibleChatClient client;

    public OpenAiLlmTextClient(OpenAiCompatibleChatClient client) {
        this.client = Objects.requireNonNull(client, "client");
    }

    @Override
    public String complete(List<ChatMessage> messages, double temperature, int maxTokens) {
        ChatResponse response = client.chatSync(new ChatRequest(messages, temperature, maxTokens, false));
        return response.content();
    }
}
