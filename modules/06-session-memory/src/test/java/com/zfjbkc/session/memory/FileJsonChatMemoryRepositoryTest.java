package com.zfjbkc.session.memory;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileJsonChatMemoryRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void saveAll_sameInstance_canReadBack() {
        FileJsonChatMemoryRepository repo = new FileJsonChatMemoryRepository(tempDir);
        List<Message> messages = List.of(
                new UserMessage("hello"),
                new AssistantMessage("hi")
        );

        repo.saveAll("session-1", messages);

        assertEquals(2, repo.findByConversationId("session-1").size());
        assertEquals("hello", repo.findByConversationId("session-1").get(0).getText());
    }

    @Test
    void saveAll_newInstance_canReadBack() {
        FileJsonChatMemoryRepository repo1 = new FileJsonChatMemoryRepository(tempDir);
        repo1.saveAll("session-1", List.of(new UserMessage("persist me")));

        FileJsonChatMemoryRepository repo2 = new FileJsonChatMemoryRepository(tempDir);

        assertEquals(1, repo2.findByConversationId("session-1").size());
        assertEquals("persist me", repo2.findByConversationId("session-1").get(0).getText());
    }

    @Test
    void differentConversationIds_doNotLeak() {
        FileJsonChatMemoryRepository repo = new FileJsonChatMemoryRepository(tempDir);
        repo.saveAll("s1", List.of(new UserMessage("apple")));
        repo.saveAll("s2", List.of(new UserMessage("banana")));

        assertEquals("apple", repo.findByConversationId("s1").get(0).getText());
        assertEquals("banana", repo.findByConversationId("s2").get(0).getText());
        assertTrue(repo.findConversationIds().containsAll(List.of("s1", "s2")));
    }

    @Test
    void pathTraversalConversationId_isRejected() {
        FileJsonChatMemoryRepository repo = new FileJsonChatMemoryRepository(tempDir);

        assertThrows(IllegalArgumentException.class,
                () -> repo.saveAll("../evil", List.of(new UserMessage("hack"))));
        assertThrows(IllegalArgumentException.class,
                () -> repo.findByConversationId("../evil"));
    }

    @Test
    void deleteByConversationId_removesFile() {
        FileJsonChatMemoryRepository repo = new FileJsonChatMemoryRepository(tempDir);
        repo.saveAll("to-delete", List.of(new UserMessage("bye")));

        repo.deleteByConversationId("to-delete");

        assertTrue(repo.findByConversationId("to-delete").isEmpty());
        assertTrue(repo.findConversationIds().isEmpty());
    }
}
