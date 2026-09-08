package com.zfjbkc.obs.tool;

import com.zfjbkc.obs.ChatMetrics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * 演示用工具集：时间查询 + 本地文档摘要；支持 {@code force-fail} 故意失败以便演练降级。
 */
public final class DemoTools {

    private static final Logger log = LoggerFactory.getLogger(DemoTools.class);
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z");

    private final Path docRoot;
    private final int maxChars;
    private final boolean forceFail;
    private final ChatMetrics chatMetrics;

    /**
     * @param projectRoot 仓库根目录
     * @param forceFail   为 true 时所有工具入口抛错
     * @param chatMetrics 工具命中计数，可为 null（仅单测）
     */
    public DemoTools(Path projectRoot, boolean forceFail, ChatMetrics chatMetrics) {
        this(projectRoot, 800, forceFail, chatMetrics);
    }

    /**
     * @param projectRoot 仓库根目录
     * @param maxChars    文档返回截断长度
     * @param forceFail   为 true 时所有工具入口抛错
     * @param chatMetrics 工具命中计数，可为 null
     */
    public DemoTools(Path projectRoot, int maxChars, boolean forceFail, ChatMetrics chatMetrics) {
        Objects.requireNonNull(projectRoot, "projectRoot");
        this.docRoot = projectRoot.resolve("doc").toAbsolutePath().normalize();
        this.maxChars = maxChars;
        this.forceFail = forceFail;
        this.chatMetrics = chatMetrics;
    }

    /**
     * 查询当前时间。
     *
     * @param timezone IANA 时区，可空；空则用系统默认时区
     * @return 格式化时间字符串
     */
    @Tool(description = "获取当前日期时间。可选 timezone，例如 Asia/Shanghai。")
    public String getCurrentDateTime(
            @ToolParam(description = "IANA 时区 ID，可空", required = false) String timezone
    ) {
        beforeTool("getCurrentDateTime", "timezone=" + timezone);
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
     * 读取 {@code doc/} 下相对路径文件的前缀内容。
     *
     * @param path 相对 doc/ 的路径，如 notes/w03-agent-paradigm.md
     * @return 文件内容或错误说明
     */
    @Tool(description = "读取项目 doc/ 目录下的 Markdown/文本文件前缀，用于回答与学习笔记相关的问题。path 为相对 doc/ 的路径。")
    public String readDoc(
            @ToolParam(description = "相对 doc/ 的文件路径，例如 notes/w03-agent-paradigm.md") String path
    ) {
        beforeTool("readDoc", "path=" + path);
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

    /**
     * 演练专用：始终失败，便于在未开 force-fail 开关时由模型主动触发降级。
     *
     * @return 不会正常返回
     */
    @Tool(description = "演练用：故意失败，用于验证降级。仅在故障演练时调用。")
    public String forceFailProbe() {
        beforeTool("forceFailProbe", "");
        throw new IllegalStateException("forced tool failure");
    }

    /**
     * 记录工具命中；若开启 force-fail 则立即抛错，由上层统一降级。
     *
     * @param name   工具名
     * @param detail 入参摘要，仅用于日志
     */
    private void beforeTool(String name, String detail) {
        log.info("[tool-call] {} {}", name, detail);
        if (chatMetrics != null) {
            chatMetrics.recordToolHit();
        }
        if (forceFail) {
            throw new IllegalStateException("forced tool failure");
        }
    }
}
