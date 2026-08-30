package com.zfjbkc.lc4j.tool;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DemoToolsTest {

    @TempDir
    Path tempDir;

    @Test
    void getCurrentDateTime_returnsFormattedTime() {
        DemoTools tools = new DemoTools(tempDir);
        String result = tools.getCurrentDateTime("Asia/Shanghai");
        assertTrue(result.matches(".*\\d{4}-\\d{2}-\\d{2}.*"));
    }

    @Test
    void getCurrentDateTime_invalidTimezone() {
        DemoTools tools = new DemoTools(tempDir);
        String result = tools.getCurrentDateTime("Not/AZone");
        assertTrue(result.contains("invalid timezone"));
    }

    @Test
    void readDoc_readsWhitelistedFile() throws Exception {
        Path doc = tempDir.resolve("doc");
        Files.createDirectories(doc);
        Files.writeString(doc.resolve("note.md"), "# Week5\nhello lc4j", StandardCharsets.UTF_8);

        DemoTools tools = new DemoTools(tempDir);
        String result = tools.readDoc("note.md");
        assertTrue(result.contains("hello lc4j"));
    }

    @Test
    void readDoc_blocksPathEscape() {
        DemoTools tools = new DemoTools(tempDir);
        String result = tools.readDoc("../secret.txt");
        assertTrue(result.contains("escapes") || result.contains("not found"));
    }

    @Test
    void readDoc_blankPath() {
        DemoTools tools = new DemoTools(tempDir);
        String result = tools.readDoc("  ");
        assertTrue(result.contains("missing path"));
    }
}
