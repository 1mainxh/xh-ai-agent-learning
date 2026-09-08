package com.zfjbkc.session.memory;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * jdbc 模式下官方 {@link JdbcChatMemoryRepository} + H2 内存库：同会话累积、跨会话隔离。
 */
@SpringBootTest(
        classes = ChatMemoryStoreConfig.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@TestPropertySource(properties = {
        "session.memory.store=jdbc",
        "session.memory.jdbc.url=jdbc:h2:mem:sessionMemoryIt;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
class JdbcChatMemoryRepositoryIT {

    @Autowired
    private ChatMemory chatMemory;

    @Autowired
    private ChatMemoryRepository chatMemoryRepository;

    @Autowired
    private DataSource dataSource;

    @Test
    void jdbcMode_wiresOfficialRepositoryAndDataSource() {
        assertNotNull(dataSource);
        assertInstanceOf(JdbcChatMemoryRepository.class, chatMemoryRepository);
    }

    @Test
    void sameConversation_accumulatesMessages() {
        chatMemory.add("s1", new UserMessage("我叫小明"));
        chatMemory.add("s1", new AssistantMessage("你好，小明"));
        chatMemory.add("s1", new UserMessage("我叫什么？"));

        assertEquals(3, chatMemory.get("s1").size());
        assertTrue(chatMemory.get("s1").get(0).getText().contains("小明"));
        assertEquals(3, chatMemoryRepository.findByConversationId("s1").size());
    }

    @Test
    void differentConversations_doNotLeak() {
        chatMemory.add("iso-a", new UserMessage("秘密是苹果"));
        chatMemory.add("iso-b", new UserMessage("秘密是香蕉"));

        assertEquals(1, chatMemory.get("iso-a").size());
        assertTrue(chatMemory.get("iso-a").get(0).getText().contains("苹果"));
        assertTrue(chatMemory.get("iso-b").get(0).getText().contains("香蕉"));
        assertEquals(0, chatMemory.get("iso-missing").size());
    }
}
