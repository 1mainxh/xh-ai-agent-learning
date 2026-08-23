package com.zfjbkc.agent.tool;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.alibaba.fastjson2.JSONObject;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ReadDocToolTest {

    @TempDir
    Path tempDir;

    @Test
    void execute_readsWhitelistedDocFile() throws Exception {
        Path doc = tempDir.resolve("doc");
        Files.createDirectories(doc);
        Files.writeString(doc.resolve("hello.md"), "# hi\ncontent", StandardCharsets.UTF_8);

        ReadDocTool tool = new ReadDocTool(tempDir);
        JSONObject args = new JSONObject();
        args.put("path", "hello.md");
        ToolResult result = tool.execute(args);
        assertTrue(result.ok());
        assertTrue(result.output().contains("content"));
    }

    @Test
    void execute_blocksPathEscape() {
        ReadDocTool tool = new ReadDocTool(tempDir);
        JSONObject args = new JSONObject();
        args.put("path", "../secret.txt");
        ToolResult result = tool.execute(args);
        assertTrue(!result.ok());
        assertTrue(result.output().contains("escapes") || result.output().contains("not found"));
    }
}
