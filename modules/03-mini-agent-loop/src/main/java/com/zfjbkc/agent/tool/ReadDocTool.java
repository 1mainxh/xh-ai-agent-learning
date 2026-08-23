package com.zfjbkc.agent.tool;

import com.alibaba.fastjson2.JSONObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * 只读文档摘要工具：仅允许读取仓库 {@code doc/} 下的文本文件。
 *
 * <p>用路径规范化防止目录穿越；这是 Agent 工具安全边界的最小示范。
 */
public final class ReadDocTool implements Tool {

    private final Path docRoot;
    private final int maxChars;

    /**
     * @param projectRoot 仓库根目录
     */
    public ReadDocTool(Path projectRoot) {
        this(projectRoot, 1200);
    }

    /**
     * @param projectRoot 仓库根目录
     * @param maxChars    返回内容截断长度，避免把整份大文档塞进上下文
     */
    public ReadDocTool(Path projectRoot, int maxChars) {
        Objects.requireNonNull(projectRoot, "projectRoot");
        this.docRoot = projectRoot.resolve("doc").toAbsolutePath().normalize();
        this.maxChars = maxChars;
    }

    @Override
    public String name() {
        return "read_doc";
    }

    @Override
    public String description() {
        return "读取 doc/ 下相对路径文本文件前若干字符。args: {\"path\":\"notes/w01-llm-basics.md\"}";
    }

    @Override
    public ToolResult execute(JSONObject args) {
        if (args == null) {
            return ToolResult.failure("missing args");
        }
        String relative = args.getString("path");
        if (relative == null || relative.isBlank()) {
            return ToolResult.failure("missing field: path");
        }
        Path target = docRoot.resolve(relative.trim()).normalize();
        if (!target.startsWith(docRoot)) {
            return ToolResult.failure("path escapes doc/: " + relative);
        }
        if (!Files.isRegularFile(target)) {
            return ToolResult.failure("file not found under doc/: " + relative);
        }
        try {
            String content = Files.readString(target, StandardCharsets.UTF_8);
            if (content.length() > maxChars) {
                content = content.substring(0, maxChars) + "\n...[truncated]";
            }
            return ToolResult.success(content);
        } catch (IOException e) {
            return ToolResult.failure("read failed: " + e.getMessage());
        }
    }
}
