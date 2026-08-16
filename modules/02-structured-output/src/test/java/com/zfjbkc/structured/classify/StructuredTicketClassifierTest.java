package com.zfjbkc.structured.classify;

import com.zfjbkc.hello.model.ChatMessage;
import com.zfjbkc.structured.model.TicketClassification;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StructuredTicketClassifierTest {

    @Test
    void classify_retriesAfterInvalidJsonThenSucceeds() {
        AtomicInteger calls = new AtomicInteger();
        StructuredTicketClassifier classifier = new StructuredTicketClassifier((messages, temperature, maxTokens) -> {
            int n = calls.incrementAndGet();
            if (n == 1) {
                return "不是合法 JSON";
            }
            return """
                    {"category":"ACCOUNT","priority":"P2","summary":"无法重置密码","confidence":0.88}
                    """;
        }, 3);

        TicketClassification result = classifier.classify("用户反馈无法重置密码", 0.0);
        assertEquals("ACCOUNT", result.category());
        assertEquals(2, calls.get());
    }

    @Test
    void classify_givesUpAfterMaxRetries() {
        StructuredTicketClassifier classifier = new StructuredTicketClassifier(
                (messages, temperature, maxTokens) -> "still bad",
                2
        );
        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> classifier.classify("随便一段文本", 0.2)
        );
        assertTrue(ex.getMessage().contains("retries"));
    }

    @Test
    void classify_promptContainsTicketTextAndJsonContract() {
        List<List<ChatMessage>> captured = new ArrayList<>();
        StructuredTicketClassifier classifier = new StructuredTicketClassifier((messages, temperature, maxTokens) -> {
            captured.add(messages);
            return """
                    {"category":"BILLING","priority":"P1","summary":"重复扣款","confidence":0.95}
                    """;
        }, 1);

        classifier.classify("我被重复扣款了", 0.0);

        String joined = captured.get(0).stream()
                .map(ChatMessage::content)
                .reduce("", (a, b) -> a + "\n" + b);
        assertTrue(joined.contains("我被重复扣款了"));
        assertTrue(joined.contains("category"));
        assertTrue(joined.contains("JSON"));
    }
}
