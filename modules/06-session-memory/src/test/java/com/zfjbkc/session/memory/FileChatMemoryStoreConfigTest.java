package com.zfjbkc.session.memory;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.TestPropertySource;

import javax.sql.DataSource;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * file 模式（默认）不得因 H2 在 classpath 上而创建 DataSource。
 */
@SpringBootTest(
        classes = ChatMemoryStoreConfig.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@TestPropertySource(properties = {
        "session.memory.store=file",
        "session.memory.file.directory=data/session-memory",
        "llm.project-root=${java.io.tmpdir}/session-memory-file-it-root"
})
class FileChatMemoryStoreConfigTest {

    @Autowired
    private ChatMemoryRepository chatMemoryRepository;

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void fileMode_usesFileRepositoryAndSkipsDataSource() {
        assertInstanceOf(FileJsonChatMemoryRepository.class, chatMemoryRepository);
        assertEquals(0, applicationContext.getBeanNamesForType(DataSource.class).length);
    }
}

class ChatMemoryStoreConfigResolveDirTest {

    @TempDir
    Path tempDir;

    @Test
    void resolveDir_joinsRelativePathToProjectRoot() {
        Path resolved = ChatMemoryStoreConfig.resolveDir("data/session-memory", tempDir.toString());
        assertEquals(tempDir.resolve("data/session-memory").normalize(), resolved);
    }

    @Test
    void resolveDir_keepsAbsolutePath() {
        Path absolute = tempDir.resolve("abs-store");
        Path resolved = ChatMemoryStoreConfig.resolveDir(absolute.toString(), "/unused-root");
        assertEquals(absolute.normalize(), resolved);
        assertTrue(resolved.isAbsolute());
    }
}
