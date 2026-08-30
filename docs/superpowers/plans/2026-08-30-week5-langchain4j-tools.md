# Week 5 LangChain4j Tools Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增 `modules/05-langchain4j-tools`，用 LangChain4j `AiServices` + `@Tool` 复刻 Week4 的 Chat+两工具能力（纯 `main` 入口），并产出 Spring AI vs LangChain4j 对比笔记。

**Architecture:** 复用 `01-hello-llm` 的 `LlmSettingsLoader` 读取 `config/llm-settings.json`，构建 `OpenAiChatModel`（DeepSeek OpenAI 兼容），再经 `AiServices.builder(Assistant).tools(DemoTools).build()` 暴露 `chat(String)`。无 Spring Boot / 无 REST。

**Tech Stack:** Java 17、Maven 多模块、LangChain4j 1.19.0（`langchain4j` + `langchain4j-open-ai`）、JUnit 5、slf4j-simple（工具日志）。

## Global Constraints

- Java 17；父 POM / 模块公共 API **中文 Javadoc**
- 配置仅 `config/llm-settings.json`（勿提交密钥）；构建用 `mvn -s .mvn/local-settings.xml ...`
- 工具对齐 W4：`getCurrentDateTime`、`readDoc`（限制 `doc/`，默认截断 800）
- **不做**：REST、持久 Memory、RAG、Spring AI 2.0
- 规格：`docs/superpowers/specs/2026-08-30-week5-langchain4j-tools-design.md`

## File Structure

| 路径 | 职责 |
|------|------|
| `pom.xml` | 注册模块；`langchain4j.version` + BOM/`dependencyManagement` |
| `modules/05-langchain4j-tools/pom.xml` | 模块依赖与 `exec-maven-plugin` |
| `.../Assistant.java` | AiServices 接口 |
| `.../tool/DemoTools.java` | `@Tool` 两方法 |
| `.../LangChain4jFactory.java` | 装配 ChatModel + Assistant |
| `.../LangChain4jToolsApp.java` | `main` 演示入口 |
| `.../tool/DemoToolsTest.java` | 工具单测（无 LLM） |
| `modules/05-langchain4j-tools/README.md` | 运行说明 |
| `doc/notes/w05-spring-ai-vs-langchain4j.md` | 对比笔记 |
| `doc/memory/PROJECT_MEMORY.md`、`.cursor/rules/project-memory.mdc` | 进度回写 |

---

### Task 1: Maven 脚手架 + DemoTools（TDD）

**Files:**
- Modify: `pom.xml`
- Create: `modules/05-langchain4j-tools/pom.xml`
- Create: `modules/05-langchain4j-tools/src/test/java/com/zfjbkc/lc4j/tool/DemoToolsTest.java`
- Create: `modules/05-langchain4j-tools/src/main/java/com/zfjbkc/lc4j/tool/DemoTools.java`

**Interfaces:**
- Consumes: 无
- Produces: `DemoTools(Path projectRoot)` / `DemoTools(Path projectRoot, int maxChars)`；`String getCurrentDateTime(String timezone)`；`String readDoc(String path)`

- [ ] **Step 1: 父 POM 注册模块与 LangChain4j 版本**

在根 `pom.xml` 的 `<modules>` 增加：

```xml
<module>modules/05-langchain4j-tools</module>
```

在 `<properties>` 增加：

```xml
<langchain4j.version>1.19.0</langchain4j.version>
```

在 `<dependencyManagement><dependencies>` 增加：

```xml
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-bom</artifactId>
    <version>${langchain4j.version}</version>
    <type>pom</type>
    <scope>import</scope>
</dependency>
```

- [ ] **Step 2: 创建模块 `pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.zfjbkc</groupId>
        <artifactId>ai-agent-learing</artifactId>
        <version>1.0</version>
        <relativePath>../../pom.xml</relativePath>
    </parent>

    <artifactId>05-langchain4j-tools</artifactId>
    <name>05-langchain4j-tools</name>
    <description>Week 5: LangChain4j AiServices + Tools 对照 Spring AI</description>

    <dependencies>
        <dependency>
            <groupId>com.zfjbkc</groupId>
            <artifactId>01-hello-llm</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>dev.langchain4j</groupId>
            <artifactId>langchain4j</artifactId>
        </dependency>
        <dependency>
            <groupId>dev.langchain4j</groupId>
            <artifactId>langchain4j-open-ai</artifactId>
        </dependency>
        <dependency>
            <groupId>org.slf4j</groupId>
            <artifactId>slf4j-simple</artifactId>
            <version>2.0.16</version>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
            </plugin>
            <plugin>
                <groupId>org.codehaus.mojo</groupId>
                <artifactId>exec-maven-plugin</artifactId>
                <version>3.5.0</version>
                <configuration>
                    <mainClass>com.zfjbkc.lc4j.LangChain4jToolsApp</mainClass>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 3: 写失败单测 `DemoToolsTest`**

```java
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
```

- [ ] **Step 4: 运行单测确认失败**

Run:

```bash
mvn -s .mvn/local-settings.xml -pl modules/05-langchain4j-tools -am test
```

Expected: 编译失败（找不到 `DemoTools`）或测试失败。

- [ ] **Step 5: 实现 `DemoTools`**

```java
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
```

- [ ] **Step 6: 再跑单测确认通过**

Run:

```bash
mvn -s .mvn/local-settings.xml -pl modules/05-langchain4j-tools -am test
```

Expected: `BUILD SUCCESS`，`DemoToolsTest` 全部通过。

- [ ] **Step 7: Commit**

```bash
git add pom.xml modules/05-langchain4j-tools/pom.xml \
  modules/05-langchain4j-tools/src/main/java/com/zfjbkc/lc4j/tool/DemoTools.java \
  modules/05-langchain4j-tools/src/test/java/com/zfjbkc/lc4j/tool/DemoToolsTest.java
git commit -m "$(cat <<'EOF'
Add Week 5 LangChain4j module scaffold and DemoTools.

EOF
)"
```

---

### Task 2: Assistant + Factory + main 入口

**Files:**
- Create: `modules/05-langchain4j-tools/src/main/java/com/zfjbkc/lc4j/Assistant.java`
- Create: `modules/05-langchain4j-tools/src/main/java/com/zfjbkc/lc4j/LangChain4jFactory.java`
- Create: `modules/05-langchain4j-tools/src/main/java/com/zfjbkc/lc4j/LangChain4jToolsApp.java`
- Create: `modules/05-langchain4j-tools/README.md`

**Interfaces:**
- Consumes: `DemoTools`；`LlmSettingsLoader.load(Path)`；`LlmSettings(baseUrl, apiKey, model)`
- Produces: `Assistant.chat(String)`；`LangChain4jFactory.createAssistant(Path)`；`LangChain4jToolsApp.main(String[])`

- [ ] **Step 1: 定义 `Assistant` 接口**

```java
package com.zfjbkc.lc4j;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

/**
 * LangChain4j AiServices 助手接口（对照 Spring AI {@code ChatClient}）。
 */
public interface Assistant {

    /**
     * 与用户对话；需要时由框架自动调用已注册工具。
     *
     * @param userMessage 用户输入
     * @return 模型最终文本答复
     */
    @SystemMessage("""
            你是企业助手。需要实时时间或项目文档内容时，必须调用工具，不要编造。
            回答使用简洁中文。
            """)
    String chat(@UserMessage String userMessage);
}
```

- [ ] **Step 2: 实现 `LangChain4jFactory`**

```java
package com.zfjbkc.lc4j;

import com.zfjbkc.hello.config.LlmSettingsLoader;
import com.zfjbkc.hello.model.LlmSettings;
import com.zfjbkc.lc4j.tool.DemoTools;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;

/**
 * 从仓库配置装配 OpenAI 兼容 ChatModel 与带工具的 Assistant。
 */
public final class LangChain4jFactory {

    private LangChain4jFactory() {
    }

    /**
     * @param projectRoot 仓库根（含 {@code config/llm-settings.json} 与 {@code doc/}）
     * @return 已挂载 DemoTools 的 Assistant
     */
    public static Assistant createAssistant(Path projectRoot) {
        Objects.requireNonNull(projectRoot, "projectRoot");
        LlmSettings settings = LlmSettingsLoader.load(projectRoot);
        ChatModel model = OpenAiChatModel.builder()
                .baseUrl(settings.baseUrl())
                .apiKey(settings.apiKey())
                .modelName(settings.model())
                .timeout(Duration.ofSeconds(60))
                .logRequests(false)
                .logResponses(false)
                .build();
        return AiServices.builder(Assistant.class)
                .chatModel(model)
                .tools(new DemoTools(projectRoot))
                .build();
    }
}
```

说明：若运行时 DeepSeek 404，将 `baseUrl` 改为带 `/v1` 的形式（与本机 `llm-settings.json` 对齐；W4 Spring AI 直接使用同一 `baseUrl` 字段）。

- [ ] **Step 3: 实现 `LangChain4jToolsApp`**

```java
package com.zfjbkc.lc4j;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Week5 入口：纯库演示 LangChain4j Chat + Tools（对照 Week4 Boot 服务）。
 */
public final class LangChain4jToolsApp {

    private LangChain4jToolsApp() {
    }

    /**
     * @param args 若有参数则整行拼成一条用户问题；否则跑默认两问
     */
    public static void main(String[] args) {
        Path root = resolveProjectRoot();
        Assistant assistant = LangChain4jFactory.createAssistant(root);

        List<String> prompts = new ArrayList<>();
        if (args != null && args.length > 0) {
            prompts.add(String.join(" ", args));
        } else {
            prompts.add("现在上海几点？请调用工具查询。");
            prompts.add("请用工具读取 notes/w04-spring-ai-tools.md 并一句话概括本周目标。");
        }

        for (String prompt : prompts) {
            System.out.println("=== user ===");
            System.out.println(prompt);
            System.out.println("=== assistant ===");
            System.out.println(assistant.chat(prompt));
            System.out.println();
        }
    }

    private static Path resolveProjectRoot() {
        Path cwd = Path.of("").toAbsolutePath().normalize();
        if (cwd.getFileName() != null && "05-langchain4j-tools".equals(cwd.getFileName().toString())) {
            return cwd.getParent().getParent();
        }
        if (Files.exists(cwd.resolve("config/llm-settings.json"))
                || Files.exists(cwd.resolve("config/llm-settings.example.json"))
                || Files.exists(cwd.resolve("modules"))) {
            return cwd;
        }
        Path parent = cwd.getParent();
        if (parent != null && Files.exists(parent.resolve("config/llm-settings.json"))) {
            return parent;
        }
        return cwd;
    }
}
```

- [ ] **Step 4: 写 `README.md`**

```markdown
# 05-langchain4j-tools（Week 5）

用 LangChain4j `AiServices` + `@Tool` 复刻 Week4 最小能力（Chat + 时间/读文档），**无 Spring Boot**。

## 运行

先确保仓库根有 `config/llm-settings.json`，再：

```bash
mvn -s .mvn/local-settings.xml -pl modules/05-langchain4j-tools -am test
mvn -s .mvn/local-settings.xml -pl modules/05-langchain4j-tools -am exec:java
```

自定义问题：

```bash
mvn -s .mvn/local-settings.xml -pl modules/05-langchain4j-tools -am exec:java \
  -Dexec.args='现在几点？'
```

## 对照

| | Week4 Spring AI | Week5 LangChain4j |
|--|-----------------|-------------------|
| 入口 | Boot `:8084/api/chat` | `main` + `exec:java` |
| 高层 API | `ChatClient` | `AiServices` / `Assistant` |
| 工具 | `@Tool` + `defaultTools` | `@Tool` + `.tools(...)` |

对比笔记见 `doc/notes/w05-spring-ai-vs-langchain4j.md`。
```

- [ ] **Step 5: 编译（单测仍应通过）**

Run:

```bash
mvn -s .mvn/local-settings.xml -pl modules/05-langchain4j-tools -am test
```

Expected: `BUILD SUCCESS`。

- [ ] **Step 6: 可选 live 验收（需本机密钥）**

Run:

```bash
mvn -s .mvn/local-settings.xml -pl modules/05-langchain4j-tools -am exec:java
```

Expected: 日志出现 `[tool-call] getCurrentDateTime` 与/或 `[tool-call] readDoc`，控制台有中文答复。

- [ ] **Step 7: Commit**

```bash
git add modules/05-langchain4j-tools/src/main/java/com/zfjbkc/lc4j \
  modules/05-langchain4j-tools/README.md
git commit -m "$(cat <<'EOF'
Wire LangChain4j AiServices chat demo with tools.

EOF
)"
```

---

### Task 3: 对比笔记 + 项目记忆回写

**Files:**
- Create: `doc/notes/w05-spring-ai-vs-langchain4j.md`
- Modify: `doc/memory/PROJECT_MEMORY.md`
- Modify: `.cursor/rules/project-memory.mdc`

**Interfaces:**
- Consumes: Task 1–2 已落地的模块行为
- Produces: 对比笔记与「下一步 Week6」记忆

- [ ] **Step 1: 写对比笔记**

创建 `doc/notes/w05-spring-ai-vs-langchain4j.md`：

```markdown
# Spring AI vs LangChain4j（Week 5）

> 验收：能说清「为什么主选 Spring AI」（结合 Spring 背景）。

## 对照表

| 维度 | Spring AI（W4） | LangChain4j（W5） |
|------|-----------------|-------------------|
| 入口抽象 | `ChatClient` | `AiServices` + 业务接口 |
| 工具声明 | `@Tool` + `defaultTools(obj)` | `@Tool` + `.tools(obj)` |
| 与 Spring | Boot starter 一等公民 | 可纯库使用，Boot 需自行拼 |
| 生态重心 | Spring 企业栈、可观测/安全易接 | LLM 原语「库化」、多集成面广 |
| 上手（本仓库） | 需环境监听器桥接配置 | `OpenAiChatModel.builder` 更直 |
| 社区 | Spring 官方叙事 | 独立开源，文档偏教程 |

## 第三极：手写循环（W3）

W3 自己解析 `tool_call`/`final`；W4/W5 把 tool loop 藏进框架。面试可讲：先手写建立心智，再框架提效。

## Memory / RAG 对应物（本周不实现）

| 概念 | Spring AI | LangChain4j |
|------|-----------|-------------|
| 短记忆 | ChatMemory Advisor 等 | `ChatMemory` / `MessageWindowChatMemory` |
| RAG | Advisor + VectorStore | `ContentRetriever` / `RetrievalAugmentor` |

留给 Week6+。

## 为什么主选 Spring AI

1. 已有约 6 年 Java/Spring 背景，Boot 运维、配置、测试、拦截器心智可复用。
2. 目标岗位偏「企业内 LLM 应用工程」，与 Spring 生态粘合成本更低。
3. LangChain4j 作为**辅线对照**：理解库式抽象、面试对比谈资；主线交付仍走 Spring AI。

## 本周命令

```bash
mvn -s .mvn/local-settings.xml -pl modules/05-langchain4j-tools -am test
mvn -s .mvn/local-settings.xml -pl modules/05-langchain4j-tools -am exec:java
```
```

- [ ] **Step 2: 回写 `PROJECT_MEMORY.md`**

将进度改为 Week 1–5 ✅；下一步 Week 6 会话记忆；保留硬约定；更新「下次开场提示」为 Week6 方向。

要点（实现时写成完整文件，勿留 TBD）：

- 当前进度：Week 1–5 ✅；下一步 **Week 6：会话记忆与多轮状态**
- W5 一行：`05-langchain4j-tools` — AiServices + `@Tool`，`exec:java`，笔记 `w05-spring-ai-vs-langchain4j.md`
- 架构决策补充：W5 用纯库入口突显「库 vs 框架」对比

- [ ] **Step 3: 同步 `.cursor/rules/project-memory.mdc` 压缩版**

- Week 5 ✅；下一步 Week 6 Memory
- Week 6 边界：会话级 Memory（内存→可选 Redis/DB），带 sessionId；不做本周已完成的 LangChain4j 对照

- [ ] **Step 4: Commit**

```bash
git add doc/notes/w05-spring-ai-vs-langchain4j.md \
  doc/memory/PROJECT_MEMORY.md \
  .cursor/rules/project-memory.mdc
git commit -m "$(cat <<'EOF'
Document Spring AI vs LangChain4j and advance project memory to Week 6.

EOF
)"
```

---

## Spec coverage (self-review)

| 规格项 | 对应 Task |
|--------|-----------|
| 模块 `05-langchain4j-tools` + 依赖 | Task 1 |
| AiServices + `@Tool` 两工具对齐 W4 | Task 1–2 |
| 复用 `llm-settings.json` | Task 2 Factory |
| 纯 `main` / 无 REST | Task 2 App |
| 单测工具路径 | Task 1 |
| 对比笔记 | Task 3 |
| 记忆回写 | Task 3 |
| 非目标（Memory/RAG/Boot） | 全局约束，未安排任务 |

## Placeholder / type check

- 版本钉死 `1.19.0`；类名 `Assistant` / `DemoTools` / `LangChain4jFactory` / `LangChain4jToolsApp` 全程一致。
- `@Tool` / `@P` 包名：`dev.langchain4j.agent.tool`；AiServices：`dev.langchain4j.service`。
