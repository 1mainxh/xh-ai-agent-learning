package com.zfjbkc.springai.tool;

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
        assertTrue(result.contains("CST") || result.contains("Asia/Shanghai") || result.matches(".*\\d{4}-\\d{2}-\\d{2}.*"));
    }

    @Test
    void readDoc_readsWhitelistedFile() throws Exception {
        Path doc = tempDir.resolve("doc");
        Files.createDirectories(doc);
        Files.writeString(doc.resolve("note.md"), "# Week4\nhello tool", StandardCharsets.UTF_8);

        DemoTools tools = new DemoTools(tempDir);
        String result = tools.readDoc("note.md");
        assertTrue(result.contains("hello tool"));
    }

    @Test
    void readDoc_blocksPathEscape() {
        DemoTools tools = new DemoTools(tempDir);
        String result = tools.readDoc("../secret.txt");
        assertTrue(result.contains("escapes") || result.contains("not found"));
    }
}
