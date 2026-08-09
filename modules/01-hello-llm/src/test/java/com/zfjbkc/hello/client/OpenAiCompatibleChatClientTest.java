package com.zfjbkc.hello.client;

import com.zfjbkc.hello.model.ChatMessage;
import com.zfjbkc.hello.model.ChatRequest;
import com.zfjbkc.hello.model.ChatResponse;
import com.zfjbkc.hello.model.LlmSettings;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenAiCompatibleChatClientTest {

    @Test
    void chatSync_parsesAssistantContentAndUsage() {
        String body = """
                {
                  "id": "chatcmpl-test",
                  "choices": [
                    {
                      "index": 0,
                      "message": {"role": "assistant", "content": "你好，我是 HelloLLM"},
                      "finish_reason": "stop"
                    }
                  ],
                  "usage": {"prompt_tokens": 12, "completion_tokens": 8, "total_tokens": 20}
                }
                """;

        RecordingTransport transport = new RecordingTransport(200, body, false);
        OpenAiCompatibleChatClient client = new OpenAiCompatibleChatClient(settings(), transport);

        ChatResponse response = client.chatSync(new ChatRequest(
                List.of(ChatMessage.user("用一句话介绍你自己")),
                0.2,
                64,
                false
        ));

        assertEquals("你好，我是 HelloLLM", response.content());
        assertEquals("stop", response.finishReason());
        assertEquals(20, response.usage().totalTokens());
        assertTrue(transport.lastUrl().endsWith("/chat/completions"));
        assertTrue(transport.lastRequestBody().contains("\"stream\":false"));
        assertTrue(transport.lastRequestBody().contains("\"model\":\"deepseek-chat\""));
    }

    @Test
    void chatStream_aggregatesDeltaContent() {
        String sse = """
                data: {"id":"1","choices":[{"delta":{"role":"assistant","content":"你"},"finish_reason":null}]}

                data: {"id":"1","choices":[{"delta":{"content":"好"},"finish_reason":null}]}

                data: {"id":"1","choices":[{"delta":{},"finish_reason":"stop"}]}

                data: [DONE]

                """;

        RecordingTransport transport = new RecordingTransport(200, sse, true);
        OpenAiCompatibleChatClient client = new OpenAiCompatibleChatClient(settings(), transport);

        List<String> deltas = new ArrayList<>();
        AtomicReference<String> finish = new AtomicReference<>();
        String full = client.chatStream(
                new ChatRequest(List.of(ChatMessage.user("hi")), 0.0, 32, true),
                deltas::add,
                finish::set
        );

        assertEquals("你好", full);
        assertEquals(List.of("你", "好"), deltas);
        assertEquals("stop", finish.get());
        assertTrue(transport.lastRequestBody().contains("\"stream\":true"));
    }

    private static LlmSettings settings() {
        return new LlmSettings(
                "https://api.deepseek.com",
                "test-key",
                "deepseek-chat"
        );
    }

    private static final class RecordingTransport implements HttpTransport {
        private final int status;
        private final String body;
        private final boolean stream;
        private String lastUrl;
        private String lastRequestBody;

        private RecordingTransport(int status, String body, boolean stream) {
            this.status = status;
            this.body = body;
            this.stream = stream;
        }

        @Override
        public HttpResponse exchange(String url, String jsonBody, boolean expectStream) {
            this.lastUrl = url;
            this.lastRequestBody = jsonBody;
            return new HttpResponse(
                    status,
                    new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)),
                    stream
            );
        }

        String lastUrl() {
            return lastUrl;
        }

        String lastRequestBody() {
            return lastRequestBody;
        }
    }
}
