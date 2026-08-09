package com.zfjbkc.hello.client;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.zfjbkc.hello.model.ChatMessage;
import com.zfjbkc.hello.model.ChatRequest;
import com.zfjbkc.hello.model.ChatResponse;
import com.zfjbkc.hello.model.LlmSettings;
import com.zfjbkc.hello.model.TokenUsage;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.function.Consumer;

public final class OpenAiCompatibleChatClient {

    private final LlmSettings settings;
    private final HttpTransport transport;

    public OpenAiCompatibleChatClient(LlmSettings settings, HttpTransport transport) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.transport = Objects.requireNonNull(transport, "transport");
    }

    public ChatResponse chatSync(ChatRequest request) {
        String payload = toJson(request.withStream(false));
        try (HttpTransport.HttpResponse httpResponse =
                     transport.exchange(settings.chatCompletionsUrl(), payload, false)) {
            String body = new String(httpResponse.body().readAllBytes(), StandardCharsets.UTF_8);
            if (httpResponse.statusCode() < 200 || httpResponse.statusCode() >= 300) {
                throw new IllegalStateException("LLM HTTP " + httpResponse.statusCode() + ": " + body);
            }
            return parseSync(body);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to parse sync chat response", e);
        }
    }

    public String chatStream(ChatRequest request, Consumer<String> onDelta, Consumer<String> onFinish) {
        String payload = toJson(request.withStream(true));
        StringBuilder full = new StringBuilder();
        try (HttpTransport.HttpResponse httpResponse =
                     transport.exchange(settings.chatCompletionsUrl(), payload, true)) {
            if (httpResponse.statusCode() < 200 || httpResponse.statusCode() >= 300) {
                String err = new String(httpResponse.body().readAllBytes(), StandardCharsets.UTF_8);
                throw new IllegalStateException("LLM HTTP " + httpResponse.statusCode() + ": " + err);
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(httpResponse.body(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.isBlank() || line.startsWith(":")) {
                        continue;
                    }
                    if (!line.startsWith("data:")) {
                        continue;
                    }
                    String data = line.substring("data:".length()).trim();
                    if ("[DONE]".equals(data)) {
                        break;
                    }
                    JSONObject root = JSON.parseObject(data);
                    JSONObject choice = firstChoice(root);
                    JSONObject delta = choice.getJSONObject("delta");
                    if (delta != null) {
                        String content = delta.getString("content");
                        if (content != null) {
                            full.append(content);
                            if (onDelta != null) {
                                onDelta.accept(content);
                            }
                        }
                    }
                    String finishReason = choice.getString("finish_reason");
                    if (finishReason != null && !finishReason.isBlank() && onFinish != null) {
                        onFinish.accept(finishReason);
                    }
                }
            }
            return full.toString();
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to parse streaming chat response", e);
        }
    }

    private String toJson(ChatRequest request) {
        JSONObject root = new JSONObject();
        root.put("model", settings.model());
        root.put("stream", request.stream());
        if (request.temperature() != null) {
            root.put("temperature", request.temperature());
        }
        if (request.maxTokens() != null) {
            root.put("max_tokens", request.maxTokens());
        }
        JSONArray messages = new JSONArray();
        for (ChatMessage message : request.messages()) {
            JSONObject item = new JSONObject();
            item.put("role", message.role());
            item.put("content", message.content());
            messages.add(item);
        }
        root.put("messages", messages);
        return root.toJSONString();
    }

    private ChatResponse parseSync(String body) {
        JSONObject root = JSON.parseObject(body);
        JSONObject choice = firstChoice(root);
        JSONObject message = choice.getJSONObject("message");
        String content = message == null ? "" : message.getString("content");
        if (content == null) {
            content = "";
        }
        String finishReason = choice.getString("finish_reason");
        JSONObject usageNode = root.getJSONObject("usage");
        TokenUsage usage = new TokenUsage(
                usageNode == null ? 0 : usageNode.getIntValue("prompt_tokens", 0),
                usageNode == null ? 0 : usageNode.getIntValue("completion_tokens", 0),
                usageNode == null ? 0 : usageNode.getIntValue("total_tokens", 0)
        );
        return new ChatResponse(content, finishReason, usage);
    }

    private static JSONObject firstChoice(JSONObject root) {
        if (root == null) {
            return new JSONObject();
        }
        JSONArray choices = root.getJSONArray("choices");
        if (choices == null || choices.isEmpty()) {
            return new JSONObject();
        }
        JSONObject choice = choices.getJSONObject(0);
        return choice == null ? new JSONObject() : choice;
    }
}
