package com.zfjbkc.session.memory;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatMemoryIsolationTest {

    @Test
    void sameConversation_accumulatesMessages() {
        ChatMemory memory = MessageWindowChatMemory.builder().maxMessages(20).build();
        memory.add("s1", new UserMessage("我叫小明"));
        memory.add("s1", new AssistantMessage("你好，小明"));
        memory.add("s1", new UserMessage("我叫什么？"));

        assertEquals(3, memory.get("s1").size());
        assertTrue(memory.get("s1").get(0).getText().contains("小明"));
    }

    @Test
    void differentConversations_doNotLeak() {
        ChatMemory memory = MessageWindowChatMemory.builder().maxMessages(20).build();
        memory.add("s1", new UserMessage("秘密是苹果"));
        memory.add("s2", new UserMessage("秘密是香蕉"));

        assertEquals(1, memory.get("s1").size());
        assertTrue(memory.get("s1").get(0).getText().contains("苹果"));
        assertTrue(memory.get("s2").get(0).getText().contains("香蕉"));
        assertEquals(0, memory.get("s3").size());
    }
}
