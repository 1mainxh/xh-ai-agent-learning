package com.zfjbkc.structured.classify;

import com.zfjbkc.hello.client.OpenAiCompatibleChatClient;
import com.zfjbkc.hello.model.ChatMessage;
import com.zfjbkc.hello.model.ChatRequest;
import com.zfjbkc.hello.model.ChatResponse;

import java.util.List;
import java.util.Objects;

/**
 * 基于 Week1 OpenAI 兼容客户端的 {@link LlmTextClient} 适配器。
 *
 * <p>统一走同步调用：结构化抽取需要完整 JSON，流式对校验帮助有限。
 */
public final class OpenAiLlmTextClient implements LlmTextClient {

    private final OpenAiCompatibleChatClient client;

    /**
     * @param client Week1 同步/流式聊天客户端
     */
    public OpenAiLlmTextClient(OpenAiCompatibleChatClient client) {
        this.client = Objects.requireNonNull(client, "client must not be empty");
    }

    @Override
    public String complete(List<ChatMessage> messages, double temperature, int maxTokens) {
        ChatResponse response = client.chatSync(new ChatRequest(messages, temperature, maxTokens, false));
        return response.content();
    }
}
