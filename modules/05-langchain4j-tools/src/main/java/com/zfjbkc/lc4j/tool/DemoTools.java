package com.zfjbkc.lc4j.tool;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * LangChain4j 演示工具：时间查询 + 本地文档读取（对齐 Week4）。
 */
public final class DemoTools {

    private static final Logger log = LoggerFactory.getLogger(DemoTools.class);
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z");

    private final Path docRoot;
    private final int maxChars;

    /**
     * @param projectRoot 仓库根目录
     */
    public DemoTools(Path projectRoot) {
        this(projectRoot, 800);
    }

    /**
     * @param projectRoot 仓库根目录
     * @param maxChars    文档返回截断长度
     */
    public DemoTools(Path projectRoot, int maxChars) {
        Objects.requireNonNull(projectRoot, "projectRoot");
        this.docRoot = projectRoot.resolve("doc").toAbsolutePath().normalize();
        this.maxChars = maxChars;
    }

    /**
     * 查询当前时间。
     *
     * @param timezone IANA 时区，可空
     * @return 格式化时间或错误说明
     */
    @Tool("获取当前日期时间。可选 timezone，例如 Asia/Shanghai。")
    public String getCurrentDateTime(
            @P("IANA 时区 ID，可空") String timezone
    ) {
        log.info("[tool-call] getCurrentDateTime timezone={}", timezone);
        ZoneId zoneId;
        try {
            zoneId = (timezone == null || timezone.isBlank())
                    ? ZoneId.systemDefault()
                    : ZoneId.of(timezone.trim());
        } catch (Exception e) {
            return "invalid timezone: " + timezone;
        }
        String result = ZonedDateTime.now(zoneId).format(FORMATTER);
        log.info("[tool-result] getCurrentDateTime => {}", result);
        return result;
    }

    /**
     * 读取 {@code doc/} 下相对路径文件前缀。
     *
     * @param path 相对 doc/ 的路径
     * @return 内容或错误说明
     */
    @Tool("读取项目 doc/ 目录下的 Markdown/文本文件前缀。path 为相对 doc/ 的路径。")
    public String readDoc(
            @P("相对 doc/ 的文件路径，例如 notes/w04-spring-ai-tools.md") String path
    ) {
        log.info("[tool-call] readDoc path={}", path);
        if (path == null || path.isBlank()) {
            return "missing path";
        }
        Path target = docRoot.resolve(path.trim()).normalize();
        if (!target.startsWith(docRoot)) {
            return "path escapes doc/: " + path;
        }
        if (!Files.isRegularFile(target)) {
            return "file not found under doc/: " + path;
        }
        try {
            String content = Files.readString(target, StandardCharsets.UTF_8);
            if (content.length() > maxChars) {
                content = content.substring(0, maxChars) + "\n...[truncated]";
            }
            log.info("[tool-result] readDoc path={} chars={}", path, content.length());
            return content;
        } catch (IOException e) {
            return "read failed: " + e.getMessage();
        }
    }
}
