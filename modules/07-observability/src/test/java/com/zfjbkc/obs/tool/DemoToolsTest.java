package com.zfjbkc.obs.tool;

import com.zfjbkc.obs.ChatMetrics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DemoToolsTest {

    @TempDir
    Path tempDir;

    @Test
    void getCurrentDateTime_returnsFormattedTime() {
        DemoTools tools = new DemoTools(tempDir, false, null);
        String result = tools.getCurrentDateTime("Asia/Shanghai");
        assertTrue(result.matches(".*\\d{4}-\\d{2}-\\d{2}.*"));
    }

    @Test
    void getCurrentDateTime_invalidTimezone() {
        DemoTools tools = new DemoTools(tempDir, false, null);
        String result = tools.getCurrentDateTime("Not/AZone");
        assertTrue(result.contains("invalid timezone"));
    }

    @Test
    void readDoc_readsWhitelistedFile() throws Exception {
        Path doc = tempDir.resolve("doc");
        Files.createDirectories(doc);
        Files.writeString(doc.resolve("note.md"), "# Week7\nhello obs", StandardCharsets.UTF_8);

        DemoTools tools = new DemoTools(tempDir, false, null);
        String result = tools.readDoc("note.md");
        assertTrue(result.contains("hello obs"));
    }

    @Test
    void readDoc_blocksPathEscape() {
        DemoTools tools = new DemoTools(tempDir, false, null);
        String result = tools.readDoc("../secret.txt");
        assertTrue(result.contains("escapes") || result.contains("not found"));
    }

    @Test
    void forceFail_throwsBeforeToolWork() {
        ChatMetrics metrics = new ChatMetrics();
        DemoTools tools = new DemoTools(tempDir, true, metrics);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> tools.getCurrentDateTime("Asia/Shanghai"));
        assertEquals("forced tool failure", ex.getMessage());
        assertEquals(1, metrics.getToolHits());
    }

    @Test
    void forceFailProbe_alwaysThrows() {
        DemoTools tools = new DemoTools(tempDir, false, null);
        IllegalStateException ex = assertThrows(IllegalStateException.class, tools::forceFailProbe);
        assertEquals("forced tool failure", ex.getMessage());
    }
}
