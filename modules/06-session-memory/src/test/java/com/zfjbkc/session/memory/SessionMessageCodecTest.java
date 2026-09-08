package com.zfjbkc.session.memory;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionMessageCodecTest {

    private final SessionMessageCodec codec = new SessionMessageCodec();

    @Test
    void userAndAssistantMessages_roundTrip() {
        List<Message> original = List.of(
                new UserMessage("我叫小明"),
                new AssistantMessage("你好，小明")
        );

        List<Message> restored = codec.fromJson(codec.toJson(original));

        assertEquals(2, restored.size());
        assertEquals(MessageType.USER, restored.get(0).getMessageType());
        assertEquals("我叫小明", restored.get(0).getText());
        assertEquals(MessageType.ASSISTANT, restored.get(1).getMessageType());
        assertEquals("你好，小明", restored.get(1).getText());
    }

    @Test
    void systemMessage_roundTrip() {
        List<Message> original = List.of(new SystemMessage("你是助手"));

        List<Message> restored = codec.fromJson(codec.toJson(original));

        assertEquals(1, restored.size());
        assertEquals(MessageType.SYSTEM, restored.get(0).getMessageType());
        assertEquals("你是助手", restored.get(0).getText());
    }

    @Test
    void unknownType_throwsClearException() {
        String json = """
                [{"type":"UNKNOWN","text":"hello"}]
                """;

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> codec.fromJson(json));
        assertTrue(ex.getMessage().contains("UNKNOWN"));
    }
}
